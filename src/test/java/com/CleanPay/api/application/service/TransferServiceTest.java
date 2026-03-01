package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.dto.TransferCommand;
import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransferRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import java.util.UUID;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountService accountService;

    @Mock
    private TransactionService transactionService;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private TransferService transferService;

    private Account buildActiveAccount(UUID id, BigDecimal balance) {
        return Account.builder()
                .id(id)
                .holder_name("Pedro Silva")
                .balance(balance)
                .status(AccountStatus.ACTIVE)
                .build();
    }

    private Account buildBlockedAccount(UUID id, BigDecimal balance) {
        return Account.builder()
                .id(id)
                .holder_name("Pedro Silva")
                .balance(balance)
                .status(AccountStatus.BLOCKED)
                .build();
    }

    private void stubAccountLock(UUID sourceId, Account source, UUID targetId, Account target) {
        UUID firstId = sourceId.compareTo(targetId) < 0 ? sourceId : targetId;
        UUID secondId = firstId.equals(sourceId) ? targetId : sourceId;
        Account firstAccount = firstId.equals(sourceId) ? source : target;
        Account secondAccount = firstId.equals(sourceId) ? target : source;

        when(accountRepository.findByIdWithLock(firstId)).thenReturn(Optional.of(firstAccount));
        when(accountRepository.findByIdWithLock(secondId)).thenReturn(Optional.of(secondAccount));
    }

    @Nested
    @DisplayName("Criar transferência")
    class CreateTransfer {

        @Test
        @DisplayName("Deve transferir valor válido entre duas contas ativas com saldo suficiente")
        void shouldTransferValidAmountBetweenActiveAccounts() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");

            Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);
            when(accountRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
            when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.registerWithTransfer(any(Account.class), any(BigDecimal.class),
                    any(TransactionType.class), any(String.class), any(UUID.class)))
                    .thenAnswer(inv -> Transaction.builder()
                            .id(UUID.randomUUID())
                            .accountId(((Account) inv.getArgument(0)).getId())
                            .amount(inv.getArgument(1))
                            .type(inv.getArgument(2))
                            .balanceAfter(((Account) inv.getArgument(0)).getBalance())
                            .build());

            TransferCommand command = new TransferCommand(sourceId, targetId, amount);
            Transfer result = transferService.create(command);

            assertNotNull(result);
            assertEquals(sourceId, result.getSourceAccountId());
            assertEquals(targetId, result.getTargetAccountId());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(TransferStatus.COMPLETED, result.getStatus());

            assertEquals(0, new BigDecimal("400.00").compareTo(source.getBalance()));
            assertEquals(0, new BigDecimal("300.00").compareTo(target.getBalance()));

            verify(accountRepository).saveAll(any());
            verify(transferRepository).save(any(Transfer.class));
            verify(transactionService).registerWithTransfer(eq(source), eq(amount),
                    eq(TransactionType.TRANSFER_OUT), any(String.class), any(UUID.class));
            verify(transactionService).registerWithTransfer(eq(target), eq(amount),
                    eq(TransactionType.TRANSFER_IN), any(String.class), any(UUID.class));
        }

        @Test
        @DisplayName("Deve transferir valor que deixe saldo da origem exatamente em zero")
        void shouldTransferExactBalanceLeavingSourceAtZero() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("500.00");

            Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("100.00"));

            stubAccountLock(sourceId, source, targetId, target);
            when(accountRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
            when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.registerWithTransfer(any(Account.class), any(BigDecimal.class),
                    any(TransactionType.class), any(String.class), any(UUID.class)))
                    .thenAnswer(inv -> Transaction.builder()
                            .id(UUID.randomUUID())
                            .accountId(((Account) inv.getArgument(0)).getId())
                            .amount(inv.getArgument(1))
                            .type(inv.getArgument(2))
                            .balanceAfter(((Account) inv.getArgument(0)).getBalance())
                            .build());

            TransferCommand command = new TransferCommand(sourceId, targetId, amount);
            Transfer result = transferService.create(command);

            assertNotNull(result);
            assertEquals(0, BigDecimal.ZERO.compareTo(source.getBalance()));
            assertEquals(0, new BigDecimal("600.00").compareTo(target.getBalance()));
        }

        @Test
        @DisplayName("Deve realizar múltiplas transferências sequenciais com saldo cumulativo correto")
        void shouldHandleMultipleSequentialTransfers() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildActiveAccount(sourceId, new BigDecimal("1000.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("0.00"));

            stubAccountLock(sourceId, source, targetId, target);
            when(accountRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));
            when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.registerWithTransfer(any(Account.class), any(BigDecimal.class),
                    any(TransactionType.class), any(String.class), any(UUID.class)))
                    .thenAnswer(inv -> Transaction.builder()
                            .id(UUID.randomUUID())
                            .accountId(((Account) inv.getArgument(0)).getId())
                            .amount(inv.getArgument(1))
                            .type(inv.getArgument(2))
                            .balanceAfter(((Account) inv.getArgument(0)).getBalance())
                            .build());

            transferService.create(new TransferCommand(sourceId, targetId, new BigDecimal("200.00")));
            transferService.create(new TransferCommand(sourceId, targetId, new BigDecimal("300.00")));
            transferService.create(new TransferCommand(sourceId, targetId, new BigDecimal("100.00")));

            assertEquals(0, new BigDecimal("400.00").compareTo(source.getBalance()));
            assertEquals(0, new BigDecimal("600.00").compareTo(target.getBalance()));

            verify(accountRepository, times(3)).saveAll(any());
            verify(transferRepository, times(3)).save(any(Transfer.class));
            verify(transactionService, times(3)).registerWithTransfer(eq(source), any(BigDecimal.class),
                    eq(TransactionType.TRANSFER_OUT), any(String.class), any(UUID.class));
            verify(transactionService, times(3)).registerWithTransfer(eq(target), any(BigDecimal.class),
                    eq(TransactionType.TRANSFER_IN), any(String.class), any(UUID.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for maior que o saldo da origem")
        void shouldThrowWhenAmountExceedsSourceBalance() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildActiveAccount(sourceId, new BigDecimal("50.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("100.00"));

            assertThrows(BusinessException.class, () -> transferService.create(command));

            assertEquals(0, new BigDecimal("50.00").compareTo(source.getBalance()));
            assertEquals(0, new BigDecimal("200.00").compareTo(target.getBalance()));
            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando conta destino não existir")
        void shouldThrowWhenTargetAccountNotFound() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            UUID firstId = sourceId.compareTo(targetId) < 0 ? sourceId : targetId;
            UUID secondId = firstId.equals(sourceId) ? targetId : sourceId;

            if (firstId.equals(targetId)) {
                when(accountRepository.findByIdWithLock(firstId))
                        .thenThrow(new ResourceNotFoundException("Conta"));
            } else {
                Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
                when(accountRepository.findByIdWithLock(firstId)).thenReturn(Optional.of(source));
                when(accountRepository.findByIdWithLock(secondId))
                        .thenThrow(new ResourceNotFoundException("Conta"));
            }

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("100.00"));

            assertThrows(ResourceNotFoundException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando conta origem não existir")
        void shouldThrowWhenSourceAccountNotFound() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            UUID firstId = sourceId.compareTo(targetId) < 0 ? sourceId : targetId;
            UUID secondId = firstId.equals(sourceId) ? targetId : sourceId;

            if (firstId.equals(sourceId)) {
                when(accountRepository.findByIdWithLock(firstId))
                        .thenThrow(new ResourceNotFoundException("Conta"));
            } else {
                Account target = buildActiveAccount(targetId, new BigDecimal("200.00"));
                when(accountRepository.findByIdWithLock(firstId)).thenReturn(Optional.of(target));
                when(accountRepository.findByIdWithLock(secondId))
                        .thenThrow(new ResourceNotFoundException("Conta"));
            }

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("100.00"));

            assertThrows(ResourceNotFoundException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando origem e destino forem a mesma conta")
        void shouldThrowWhenSourceEqualsTarget() {
            UUID sameId = UUID.randomUUID();

            TransferCommand command = new TransferCommand(sameId, sameId, new BigDecimal("100.00"));

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transferService.create(command)
            );

            assertEquals("Não é permitido transferir para a mesma conta.", exception.getMessage());
            verify(accountRepository, never()).findByIdWithLock(any());
            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando conta destino estiver bloqueada")
        void shouldThrowWhenTargetAccountIsBlocked() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildBlockedAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("100.00"));

            assertThrows(BusinessException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando conta origem estiver bloqueada")
        void shouldThrowWhenSourceAccountIsBlocked() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildBlockedAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("100.00"));

            assertThrows(BusinessException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for zero")
        void shouldThrowWhenAmountIsZero() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);

            TransferCommand command = new TransferCommand(sourceId, targetId, BigDecimal.ZERO);

            assertThrows(BusinessException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for negativo")
        void shouldThrowWhenAmountIsNegative() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildActiveAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("-50.00"));

            assertThrows(BusinessException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve realizar rollback total quando falha parcial ocorrer no crédito do destino")
        void shouldRollbackWhenCreditToTargetFails() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            Account source = buildActiveAccount(sourceId, new BigDecimal("500.00"));
            Account target = buildBlockedAccount(targetId, new BigDecimal("200.00"));

            stubAccountLock(sourceId, source, targetId, target);

            TransferCommand command = new TransferCommand(sourceId, targetId, new BigDecimal("100.00"));

            assertThrows(BusinessException.class, () -> transferService.create(command));

            verify(transferRepository, never()).save(any());
            verify(transactionService, never()).registerWithTransfer(any(), any(), any(), any(), any());
        }
    }
}
