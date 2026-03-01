package com.CleanPay.api.application.service;

import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.application.usecase.dto.DepositCommand;
import com.CleanPay.api.application.usecase.dto.WithdrawCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransactionService transactionService;

    @InjectMocks
    private AccountService accountService;

    @Nested
    @DisplayName("Criar conta")
    class CreateAccount {

        @Test
        @DisplayName("Deve criar conta com nome válido, balance = 0.00 e status = ACTIVE")
        void shouldCreateAccountWithValidName() {
            String holderName = "Pedro Silva";
            UUID generatedId = UUID.randomUUID();

            when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
                Account input = invocation.getArgument(0);
                return Account.builder()
                        .id(generatedId)
                        .holder_name(input.getHolder_name())
                        .balance(input.getBalance())
                        .status(input.getStatus())
                        .build();
            });

            Account result = accountService.create(holderName);

            assertNotNull(result);
            assertEquals(generatedId, result.getId());
            assertEquals(holderName, result.getHolder_name());
            assertEquals(0, BigDecimal.ZERO.compareTo(result.getBalance()));
            assertEquals(AccountStatus.ACTIVE, result.getStatus());
            verify(accountRepository, times(1)).save(any(Account.class));
        }

        @Test
        @DisplayName("Deve criar múltiplas contas com IDs únicos e saldo zero")
        void shouldCreateMultipleAccountsWithUniqueIds() {
            UUID id1 = UUID.randomUUID();
            UUID id2 = UUID.randomUUID();

            when(accountRepository.save(any(Account.class)))
                    .thenAnswer(invocation -> {
                        Account input = invocation.getArgument(0);
                        return Account.builder()
                                .id(id1)
                                .holder_name(input.getHolder_name())
                                .balance(input.getBalance())
                                .status(input.getStatus())
                                .build();
                    })
                    .thenAnswer(invocation -> {
                        Account input = invocation.getArgument(0);
                        return Account.builder()
                                .id(id2)
                                .holder_name(input.getHolder_name())
                                .balance(input.getBalance())
                                .status(input.getStatus())
                                .build();
                    });

            Account account1 = accountService.create("Maria");
            Account account2 = accountService.create("João");

            assertNotEquals(account1.getId(), account2.getId());
            assertEquals(0, BigDecimal.ZERO.compareTo(account1.getBalance()));
            assertEquals(0, BigDecimal.ZERO.compareTo(account2.getBalance()));
            verify(accountRepository, times(2)).save(any(Account.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando holderName for nulo")
        void shouldThrowExceptionWhenHolderNameIsNull() {
            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> accountService.create(null)
            );

            assertEquals("O nome do titular é obrigatório", exception.getMessage());
            verify(accountRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando holderName for vazio")
        void shouldThrowExceptionWhenHolderNameIsBlank() {
            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> accountService.create("   ")
            );

            assertEquals("O nome do titular é obrigatório", exception.getMessage());
            verify(accountRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Consultar saldo")
    class GetBalance {

        @Test
        @DisplayName("Deve retornar saldo correto de conta existente")
        void shouldReturnBalanceForExistingAccount() {
            UUID accountId = UUID.randomUUID();
            BigDecimal expectedBalance = new BigDecimal("150.75");

            Account account = Account.builder()
                    .id(accountId)
                    .holder_name("Pedro")
                    .balance(expectedBalance)
                    .status(AccountStatus.ACTIVE)
                    .build();

            when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

            BigDecimal result = accountService.getBalance(accountId);

            assertEquals(0, expectedBalance.compareTo(result));
            verify(accountRepository, times(1)).findById(accountId);
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException para conta inexistente")
        void shouldThrowExceptionWhenAccountNotFound() {
            UUID invalidId = UUID.randomUUID();

            when(accountRepository.findById(invalidId)).thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> accountService.getBalance(invalidId)
            );

            verify(accountRepository, times(1)).findById(invalidId);
        }
    }

    @Nested
    @DisplayName("Depósito")
    class Deposit {

        private Account buildActiveAccount(UUID id, BigDecimal balance) {
            return Account.builder()
                    .id(id)
                    .holder_name("Pedro Silva")
                    .balance(balance)
                    .status(AccountStatus.ACTIVE)
                    .build();
        }

        @Test
        @DisplayName("Deve depositar em conta com saldo zero e retornar transação com balanceAfter correto")
        void shouldDepositAndReturnTransactionWithCorrectBalanceAfter() {
            UUID accountId = UUID.randomUUID();
            UUID transactionId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");

            Account account = buildActiveAccount(accountId, BigDecimal.ZERO);

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.register(any(Account.class), eq(amount),
                    eq(TransactionType.DEPOSIT), eq("Depósito")))
                    .thenReturn(Transaction.builder()
                            .id(transactionId)
                            .accountId(accountId)
                            .type(TransactionType.DEPOSIT)
                            .amount(amount)
                            .balanceAfter(new BigDecimal("100.00"))
                            .description("Depósito")
                            .build());

            Transaction result = accountService.deposit(new DepositCommand(accountId, amount, UUID.randomUUID()));

            assertNotNull(result);
            assertEquals(transactionId, result.getId());
            assertEquals(TransactionType.DEPOSIT, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, new BigDecimal("100.00").compareTo(result.getBalanceAfter()));
            verify(accountRepository).save(any(Account.class));
            verify(transactionService).register(any(Account.class), eq(amount),
                    eq(TransactionType.DEPOSIT), eq("Depósito"));
        }

        @Test
        @DisplayName("Deve depositar em conta com saldo pré-existente e balanceAfter refletir novo saldo")
        void shouldDepositToAccountWithExistingBalance() {
            UUID accountId = UUID.randomUUID();
            BigDecimal existingBalance = new BigDecimal("250.50");
            BigDecimal amount = new BigDecimal("100.00");

            Account account = buildActiveAccount(accountId, existingBalance);

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.register(any(Account.class), eq(amount),
                    eq(TransactionType.DEPOSIT), eq("Depósito")))
                    .thenReturn(Transaction.builder()
                            .accountId(accountId)
                            .type(TransactionType.DEPOSIT)
                            .amount(amount)
                            .balanceAfter(new BigDecimal("350.50"))
                            .description("Depósito")
                            .build());

            Transaction result = accountService.deposit(new DepositCommand(accountId, amount, UUID.randomUUID()));

            assertEquals(0, new BigDecimal("350.50").compareTo(result.getBalanceAfter()));
        }

        @Test
        @DisplayName("Deve registrar balanceAfter cumulativo em múltiplos depósitos sequenciais")
        void shouldHandleMultipleSequentialDeposits() {
            UUID accountId = UUID.randomUUID();
            Account account = buildActiveAccount(accountId, BigDecimal.ZERO);

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.register(any(Account.class), any(BigDecimal.class),
                    eq(TransactionType.DEPOSIT), eq("Depósito")))
                    .thenAnswer(inv -> {
                        Account acc = inv.getArgument(0);
                        BigDecimal amt = inv.getArgument(1);
                        return Transaction.builder()
                                .accountId(acc.getId())
                                .type(TransactionType.DEPOSIT)
                                .amount(amt)
                                .balanceAfter(acc.getBalance())
                                .description("Depósito")
                                .build();
                    });

            Transaction t1 = accountService.deposit(new DepositCommand(accountId, new BigDecimal("100.00"), UUID.randomUUID()));
            Transaction t2 = accountService.deposit(new DepositCommand(accountId, new BigDecimal("50.00"), UUID.randomUUID()));
            Transaction t3 = accountService.deposit(new DepositCommand(accountId, new BigDecimal("25.00"), UUID.randomUUID()));

            assertEquals(0, new BigDecimal("100.00").compareTo(t1.getBalanceAfter()));
            assertEquals(0, new BigDecimal("150.00").compareTo(t2.getBalanceAfter()));
            assertEquals(0, new BigDecimal("175.00").compareTo(t3.getBalanceAfter()));
            verify(accountRepository, times(3)).save(any(Account.class));
            verify(transactionService, times(3)).register(any(Account.class), any(BigDecimal.class),
                    eq(TransactionType.DEPOSIT), eq("Depósito"));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException para conta inexistente")
        void shouldThrowWhenAccountNotFound() {
            UUID invalidId = UUID.randomUUID();

            when(accountRepository.findByIdWithLock(invalidId)).thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> accountService.deposit(new DepositCommand(invalidId, new BigDecimal("100.00"), UUID.randomUUID()))
            );

            verify(accountRepository, never()).save(any());
            verify(transactionService, never()).register(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for zero")
        void shouldThrowWhenAmountIsZero() {
            UUID accountId = UUID.randomUUID();
            Account account = buildActiveAccount(accountId, BigDecimal.ZERO);

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            assertThrows(
                    BusinessException.class,
                    () -> accountService.deposit(new DepositCommand(accountId, BigDecimal.ZERO, UUID.randomUUID()))
            );

            verify(transactionService, never()).register(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for negativo")
        void shouldThrowWhenAmountIsNegative() {
            UUID accountId = UUID.randomUUID();
            Account account = buildActiveAccount(accountId, BigDecimal.ZERO);

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            assertThrows(
                    BusinessException.class,
                    () -> accountService.deposit(new DepositCommand(accountId, new BigDecimal("-50.00"), UUID.randomUUID()))
            );

            verify(transactionService, never()).register(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando conta estiver bloqueada")
        void shouldThrowWhenAccountIsBlocked() {
            UUID accountId = UUID.randomUUID();
            Account account = Account.builder()
                    .id(accountId)
                    .holder_name("Pedro Silva")
                    .balance(new BigDecimal("100.00"))
                    .status(AccountStatus.BLOCKED)
                    .build();

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            assertThrows(
                    BusinessException.class,
                    () -> accountService.deposit(new DepositCommand(accountId, new BigDecimal("50.00"), UUID.randomUUID()))
            );

            verify(transactionService, never()).register(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Saque")
    class Withdraw {

        private Account buildActiveAccount(UUID id, BigDecimal balance) {
            return Account.builder()
                    .id(id)
                    .holder_name("Pedro Silva")
                    .balance(balance)
                    .status(AccountStatus.ACTIVE)
                    .build();
        }

        @Test
        @DisplayName("Deve sacar valor menor que o saldo e retornar transação WITHDRAWAL com balanceAfter correto")
        void shouldWithdrawAndReturnTransactionWithCorrectBalanceAfter() {
            UUID accountId = UUID.randomUUID();
            UUID transactionId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");

            Account account = buildActiveAccount(accountId, new BigDecimal("500.00"));

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.register(any(Account.class), eq(amount),
                    eq(TransactionType.WITHDRAWAL), eq("Saque")))
                    .thenReturn(Transaction.builder()
                            .id(transactionId)
                            .accountId(accountId)
                            .type(TransactionType.WITHDRAWAL)
                            .amount(amount)
                            .balanceAfter(new BigDecimal("400.00"))
                            .description("Saque")
                            .build());

            Transaction result = accountService.withdraw(new WithdrawCommand(accountId, amount));

            assertNotNull(result);
            assertEquals(transactionId, result.getId());
            assertEquals(TransactionType.WITHDRAWAL, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, new BigDecimal("400.00").compareTo(result.getBalanceAfter()));
            verify(accountRepository).save(any(Account.class));
            verify(transactionService).register(any(Account.class), eq(amount),
                    eq(TransactionType.WITHDRAWAL), eq("Saque"));
        }

        @Test
        @DisplayName("Deve sacar valor exatamente igual ao saldo, zerando a conta")
        void shouldWithdrawExactBalanceResultingInZero() {
            UUID accountId = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("200.00");

            Account account = buildActiveAccount(accountId, balance);

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.register(any(Account.class), eq(balance),
                    eq(TransactionType.WITHDRAWAL), eq("Saque")))
                    .thenReturn(Transaction.builder()
                            .accountId(accountId)
                            .type(TransactionType.WITHDRAWAL)
                            .amount(balance)
                            .balanceAfter(BigDecimal.ZERO)
                            .description("Saque")
                            .build());

            Transaction result = accountService.withdraw(new WithdrawCommand(accountId, balance));

            assertEquals(0, BigDecimal.ZERO.compareTo(result.getBalanceAfter()));
        }

        @Test
        @DisplayName("Deve registrar balanceAfter cumulativo em múltiplos saques sequenciais")
        void shouldHandleMultipleSequentialWithdrawals() {
            UUID accountId = UUID.randomUUID();
            Account account = buildActiveAccount(accountId, new BigDecimal("500.00"));

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any(Account.class))).thenAnswer(inv -> inv.getArgument(0));
            when(transactionService.register(any(Account.class), any(BigDecimal.class),
                    eq(TransactionType.WITHDRAWAL), eq("Saque")))
                    .thenAnswer(inv -> {
                        Account acc = inv.getArgument(0);
                        BigDecimal amt = inv.getArgument(1);
                        return Transaction.builder()
                                .accountId(acc.getId())
                                .type(TransactionType.WITHDRAWAL)
                                .amount(amt)
                                .balanceAfter(acc.getBalance())
                                .description("Saque")
                                .build();
                    });

            Transaction t1 = accountService.withdraw(new WithdrawCommand(accountId, new BigDecimal("100.00")));
            Transaction t2 = accountService.withdraw(new WithdrawCommand(accountId, new BigDecimal("150.00")));
            Transaction t3 = accountService.withdraw(new WithdrawCommand(accountId, new BigDecimal("50.00")));

            assertEquals(0, new BigDecimal("400.00").compareTo(t1.getBalanceAfter()));
            assertEquals(0, new BigDecimal("250.00").compareTo(t2.getBalanceAfter()));
            assertEquals(0, new BigDecimal("200.00").compareTo(t3.getBalanceAfter()));
            verify(accountRepository, times(3)).save(any(Account.class));
            verify(transactionService, times(3)).register(any(Account.class), any(BigDecimal.class),
                    eq(TransactionType.WITHDRAWAL), eq("Saque"));
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException para conta inexistente")
        void shouldThrowWhenAccountNotFound() {
            UUID invalidId = UUID.randomUUID();

            when(accountRepository.findByIdWithLock(invalidId)).thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> accountService.withdraw(new WithdrawCommand(invalidId, new BigDecimal("100.00")))
            );

            verify(accountRepository, never()).save(any());
            verify(transactionService, never()).register(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for zero")
        void shouldThrowWhenAmountIsZero() {
            UUID accountId = UUID.randomUUID();
            Account account = buildActiveAccount(accountId, new BigDecimal("100.00"));

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            assertThrows(
                    BusinessException.class,
                    () -> accountService.withdraw(new WithdrawCommand(accountId, BigDecimal.ZERO))
            );

            verify(transactionService, never()).register(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for negativo")
        void shouldThrowWhenAmountIsNegative() {
            UUID accountId = UUID.randomUUID();
            Account account = buildActiveAccount(accountId, new BigDecimal("100.00"));

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            assertThrows(
                    BusinessException.class,
                    () -> accountService.withdraw(new WithdrawCommand(accountId, new BigDecimal("-50.00")))
            );

            verify(transactionService, never()).register(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando conta estiver bloqueada")
        void shouldThrowWhenAccountIsBlocked() {
            UUID accountId = UUID.randomUUID();
            Account account = Account.builder()
                    .id(accountId)
                    .holder_name("Pedro Silva")
                    .balance(new BigDecimal("100.00"))
                    .status(AccountStatus.BLOCKED)
                    .build();

            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            assertThrows(
                    BusinessException.class,
                    () -> accountService.withdraw(new WithdrawCommand(accountId, new BigDecimal("50.00")))
            );

            verify(transactionService, never()).register(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("Bloqueio e Desbloqueio")
    class BlockAndActivate {

        @Test
        @DisplayName("Deve bloquear a conta com sucesso")
        void shouldBlockAccountSuccessfully() {
            UUID accountId = UUID.randomUUID();
            Account account = Account.builder()
                    .id(accountId)
                    .holder_name("Pedro")
                    .balance(BigDecimal.ZERO)
                    .status(AccountStatus.ACTIVE)
                    .build();

            when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            accountService.blockAccount(accountId);

            assertEquals(AccountStatus.BLOCKED, account.getStatus());
            verify(accountRepository, times(1)).save(account);
        }

        @Test
        @DisplayName("Deve ativar a conta com sucesso")
        void shouldActivateAccountSuccessfully() {
            UUID accountId = UUID.randomUUID();
            Account account = Account.builder()
                    .id(accountId)
                    .holder_name("Pedro")
                    .balance(BigDecimal.ZERO)
                    .status(AccountStatus.BLOCKED)
                    .build();

            when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));
            when(accountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            accountService.activateAccount(accountId);

            assertEquals(AccountStatus.ACTIVE, account.getStatus());
            verify(accountRepository, times(1)).save(account);
        }

        @Test
        @DisplayName("Deve lançar exceção ao tentar bloquear conta inexistente")
        void shouldThrowWhenBlockingNonExistentAccount() {
            UUID invalidId = UUID.randomUUID();
            when(accountRepository.findById(invalidId)).thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> accountService.blockAccount(invalidId)
            );
            verify(accountRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar exceção ao tentar ativar conta inexistente")
        void shouldThrowWhenActivatingNonExistentAccount() {
            UUID invalidId = UUID.randomUUID();
            when(accountRepository.findById(invalidId)).thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> accountService.activateAccount(invalidId)
            );
            verify(accountRepository, never()).save(any());
        }
    }
}
