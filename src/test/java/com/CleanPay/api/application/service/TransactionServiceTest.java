package com.CleanPay.api.application.service;

import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
import com.CleanPay.api.domain.repository.TransferRepository;
import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private TransferRepository transferRepository;

    @InjectMocks
    private TransactionService transactionService;

    private Account buildAccount(UUID id, BigDecimal balance) {
        return Account.builder()
                .id(id)
                .holder_name("Pedro Silva")
                .balance(balance)
                .status(AccountStatus.ACTIVE)
                .build();
    }

    private Account buildAccount(UUID id, BigDecimal balance, String status) {
        return Account.builder()
                .id(id)
                .holder_name("Pedro Silva")
                .balance(balance)
                .status(AccountStatus.valueOf(status))
                .build();
    }

    @Nested
    @DisplayName("register — Depósito")
    class RegisterDeposit {

        @Test
        @DisplayName("Deve registrar transação DEPOSIT com todos os campos mapeados corretamente")
        void shouldRegisterDepositWithCorrectFields() {
            UUID accountId = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("300.00");
            BigDecimal amount = new BigDecimal("100.00");
            Account account = buildAccount(accountId, balance);

            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Transaction result = transactionService.register(account, amount, TransactionType.DEPOSIT, "Depósito");

            assertNotNull(result);
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.DEPOSIT, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balance.compareTo(result.getBalanceAfter()));
            assertEquals("Depósito", result.getDescription());
            assertNull(result.getTransferId());
        }

        @Test
        @DisplayName("Deve delegar persistência ao TransactionRepository.save()")
        void shouldDelegateToRepository() {
            UUID accountId = UUID.randomUUID();
            Account account = buildAccount(accountId, new BigDecimal("500.00"));

            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            transactionService.register(account, new BigDecimal("50.00"), TransactionType.DEPOSIT, "Depósito");

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository, times(1)).save(captor.capture());

            Transaction saved = captor.getValue();
            assertEquals(accountId, saved.getAccountId());
            assertEquals(TransactionType.DEPOSIT, saved.getType());
            assertEquals(0, new BigDecimal("50.00").compareTo(saved.getAmount()));
            assertEquals(0, new BigDecimal("500.00").compareTo(saved.getBalanceAfter()));
        }

        @Test
        @DisplayName("Deve retornar exatamente o objeto retornado pelo repository")
        void shouldReturnPersistedTransaction() {
            UUID accountId = UUID.randomUUID();
            UUID transactionId = UUID.randomUUID();
            Account account = buildAccount(accountId, new BigDecimal("200.00"));

            Transaction persisted = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(new BigDecimal("100.00"))
                    .balanceAfter(new BigDecimal("200.00"))
                    .description("Depósito")
                    .build();

            when(transactionRepository.save(any(Transaction.class))).thenReturn(persisted);

            Transaction result = transactionService.register(account, new BigDecimal("100.00"), TransactionType.DEPOSIT, "Depósito");

            assertSame(persisted, result);
            assertEquals(transactionId, result.getId());
        }
    }

    @Nested
    @DisplayName("register — Saque")
    class RegisterWithdrawal {

        @Test
        @DisplayName("Deve registrar transação WITHDRAWAL com todos os campos mapeados corretamente")
        void shouldRegisterWithdrawalWithCorrectFields() {
            UUID accountId = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("350.00");
            BigDecimal amount = new BigDecimal("150.00");
            Account account = buildAccount(accountId, balance);

            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Transaction result = transactionService.register(account, amount, TransactionType.WITHDRAWAL, "Saque");

            assertNotNull(result);
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.WITHDRAWAL, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balance.compareTo(result.getBalanceAfter()));
            assertEquals("Saque", result.getDescription());
            assertNull(result.getTransferId());
        }

        @Test
        @DisplayName("Deve delegar persistência ao TransactionRepository.save()")
        void shouldDelegateToRepository() {
            UUID accountId = UUID.randomUUID();
            Account account = buildAccount(accountId, new BigDecimal("400.00"));

            when(transactionRepository.save(any(Transaction.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            transactionService.register(account, new BigDecimal("200.00"), TransactionType.WITHDRAWAL, "Saque");

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository, times(1)).save(captor.capture());

            Transaction saved = captor.getValue();
            assertEquals(accountId, saved.getAccountId());
            assertEquals(TransactionType.WITHDRAWAL, saved.getType());
            assertEquals(0, new BigDecimal("200.00").compareTo(saved.getAmount()));
            assertEquals(0, new BigDecimal("400.00").compareTo(saved.getBalanceAfter()));
        }
    }

    @Nested
    @DisplayName("getStatement — Consultar Extrato (Issue 06)")
    class GetStatement {

        @Test
        @DisplayName("Deve retornar lista paginada ordenada por data decrescente quando a conta existe")
        void shouldReturnPaginatedTransactionsWhenAccountExists() {
            UUID accountId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 25)
            );

            Page<Transaction> mockedPage = mock(Page.class);

            when(accountRepository.existByid(accountId)).thenReturn(true);
            when(transactionRepository.findByFilters(accountId, null, null, command.pageable())).thenReturn(mockedPage);

            Page<Transaction> result = transactionService.getStatement(command);

            assertEquals(mockedPage, result);
            verify(accountRepository, times(1)).existByid(accountId);
            verify(transactionRepository, times(1)).findByFilters(accountId, null, null, command.pageable());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando a conta não existir")
        void shouldThrowResourceNotFoundExceptionWhenAccountDoesNotExist() {
            UUID accountId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 25)
            );

            when(accountRepository.existByid(accountId)).thenReturn(false);

            ResourceNotFoundException exception = assertThrows(
                    ResourceNotFoundException.class,
                    () -> transactionService.getStatement(command)
            );

            assertEquals("Conta Não encontrada", exception.getMessage());
            verify(transactionRepository, never()).findByFilters(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando a data de início for posterior à data de fim")
        void shouldThrowBusinessExceptionWhenStartDateIsAfterEndDate() {
            UUID accountId = UUID.randomUUID();
            OffsetDateTime startDate = OffsetDateTime.parse("2024-01-01T00:00:00Z");
            OffsetDateTime endDate = OffsetDateTime.parse("2023-12-31T23:59:59Z");
            StatementCommand command = new StatementCommand(
                    accountId, startDate, endDate, PageRequest.of(0, 25)
            );

            when(accountRepository.existByid(accountId)).thenReturn(true);

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transactionService.getStatement(command)
            );

            assertEquals("A data de início não pode ser posterior à data de fim.", exception.getMessage());
            verify(transactionRepository, never()).findByFilters(any(), any(), any(), any());
        }

        @Test
        @DisplayName("Deve retornar página vazia quando a conta não possui transações")
        void shouldReturnEmptyPageWhenNoTransactionsExist() {
            UUID accountId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 25)
            );

            Page<Transaction> emptyPage = Page.empty();

            when(accountRepository.existByid(accountId)).thenReturn(true);
            when(transactionRepository.findByFilters(accountId, null, null, command.pageable())).thenReturn(emptyPage);

            Page<Transaction> result = transactionService.getStatement(command);

            assertTrue(result.isEmpty());
            assertEquals(0, result.getTotalElements());
        }
    }

    @Nested
    @DisplayName("reverse — Estorno de Transação (Issue 07)")
    class Reverse {

        @Test
        @DisplayName("Deve estornar um depósito: debita a conta e registra REVERSAL com reversedTransactionId")
        void shouldReverseDepositSuccessfully() {
            UUID transactionId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal currentBalance = new BigDecimal("300.00");

            Transaction originalTransaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(amount)
                    .balanceAfter(new BigDecimal("100.00"))
                    .description("Depósito")
                    .build();

            Account account = buildAccount(accountId, currentBalance);

            when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(originalTransaction));
            when(transactionRepository.existsByReversedTransactionId(transactionId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

            transactionService.reverse(transactionId);

            assertEquals(0, new BigDecimal("200.00").compareTo(account.getBalance()));

            verify(accountRepository).save(account);

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository).save(captor.capture());

            Transaction reversal = captor.getValue();
            assertEquals(TransactionType.REVERSAL, reversal.getType());
            assertEquals(accountId, reversal.getAccountId());
            assertEquals(0, amount.compareTo(reversal.getAmount()));
            assertEquals(0, new BigDecimal("200.00").compareTo(reversal.getBalanceAfter()));
            assertEquals(transactionId, reversal.getReversedTransactionId());
        }

        @Test
        @DisplayName("Deve estornar um saque: credita a conta e registra REVERSAL com reversedTransactionId")
        void shouldReverseWithdrawalSuccessfully() {
            UUID transactionId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("50.00");
            BigDecimal currentBalance = new BigDecimal("200.00");

            Transaction originalTransaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.WITHDRAWAL)
                    .amount(amount)
                    .balanceAfter(new BigDecimal("200.00"))
                    .description("Saque")
                    .build();

            Account account = buildAccount(accountId, currentBalance);

            when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(originalTransaction));
            when(transactionRepository.existsByReversedTransactionId(transactionId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

            transactionService.reverse(transactionId);

            assertEquals(0, new BigDecimal("250.00").compareTo(account.getBalance()));

            verify(accountRepository).save(account);

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository).save(captor.capture());

            Transaction reversal = captor.getValue();
            assertEquals(TransactionType.REVERSAL, reversal.getType());
            assertEquals(accountId, reversal.getAccountId());
            assertEquals(0, amount.compareTo(reversal.getAmount()));
            assertEquals(0, new BigDecimal("250.00").compareTo(reversal.getBalanceAfter()));
            assertEquals(transactionId, reversal.getReversedTransactionId());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando a transação não existir")
        void shouldThrowNotFoundWhenTransactionDoesNotExist() {
            UUID transactionId = UUID.randomUUID();

            when(transactionRepository.findById(transactionId)).thenReturn(Optional.empty());

            ResourceNotFoundException exception = assertThrows(
                    ResourceNotFoundException.class,
                    () -> transactionService.reverse(transactionId)
            );

            assertEquals("Transação Não encontrada", exception.getMessage());
            verify(accountRepository, never()).findByIdWithLock(any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando a transação já foi estornada")
        void shouldThrowWhenTransactionAlreadyReversed() {
            UUID transactionId = UUID.randomUUID();

            Transaction originalTransaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(UUID.randomUUID())
                    .type(TransactionType.DEPOSIT)
                    .amount(new BigDecimal("100.00"))
                    .build();

            when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(originalTransaction));
            when(transactionRepository.existsByReversedTransactionId(transactionId)).thenReturn(true);

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transactionService.reverse(transactionId)
            );

            assertEquals("Transação já estornada", exception.getMessage());
            verify(accountRepository, never()).findByIdWithLock(any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando a transação é do tipo REVERSAL")
        void shouldThrowWhenTransactionTypeIsReversal() {
            UUID transactionId = UUID.randomUUID();

            Transaction reversalTransaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(UUID.randomUUID())
                    .type(TransactionType.REVERSAL)
                    .amount(new BigDecimal("100.00"))
                    .build();

            when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(reversalTransaction));

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transactionService.reverse(transactionId)
            );

            assertEquals("Não é possível estornar uma transação do tipo REVERSAL", exception.getMessage());
            verify(accountRepository, never()).findByIdWithLock(any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando saldo insuficiente para estornar depósito")
        void shouldThrowWhenInsufficientBalanceForDepositReversal() {
            UUID transactionId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("500.00");
            BigDecimal currentBalance = new BigDecimal("100.00");

            Transaction originalTransaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(amount)
                    .build();

            Account account = buildAccount(accountId, currentBalance);

            when(transactionRepository.findById(transactionId)).thenReturn(Optional.of(originalTransaction));
            when(transactionRepository.existsByReversedTransactionId(transactionId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transactionService.reverse(transactionId)
            );

            assertEquals("Saldo Insuficente para realizar a operação", exception.getMessage());
            verify(accountRepository, never()).save(any());
            verify(transactionRepository, never()).save(any(Transaction.class));
        }
    }

    @Nested
    @DisplayName("reverseTransfer — Estorno de Transferência (Issue 07)")
    class ReverseTransfer {

        @Test
        @DisplayName("Deve estornar transferência: reverte saldos de ambas as contas, cria 2 REVERSALs e atualiza transfer.status para REVERSED")
        void shouldReverseTransferSuccessfully() {
            UUID transferId = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("200.00");

            UUID transactionInId = UUID.randomUUID();
            UUID transactionOutId = UUID.randomUUID();

            Transaction transactionIn = Transaction.builder()
                    .id(transactionInId)
                    .accountId(targetAccountId)
                    .type(TransactionType.TRANSFER_IN)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transaction transactionOut = Transaction.builder()
                    .id(transactionOutId)
                    .accountId(sourceAccountId)
                    .type(TransactionType.TRANSFER_OUT)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transfer transfer = Transfer.builder()
                    .id(transferId)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .build();

            Account targetAccount = buildAccount(targetAccountId, new BigDecimal("500.00"));
            Account sourceAccount = buildAccount(sourceAccountId, new BigDecimal("300.00"));

            when(transactionRepository.findById(transactionInId)).thenReturn(Optional.of(transactionIn));
            when(transactionRepository.existsByReversedTransactionId(transactionInId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(targetAccountId)).thenReturn(Optional.of(targetAccount));
            when(transferRepository.findById(transferId)).thenReturn(Optional.of(transfer));
            when(accountRepository.findByIdWithLock(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
            when(transactionRepository.findByTransferId(transferId)).thenReturn(List.of(transactionIn, transactionOut));
            when(transactionRepository.existsByReversedTransactionId(transactionOutId)).thenReturn(false);
            when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

            transactionService.reverse(transactionInId);

            // TRANSFER_IN reversal: target account debited
            assertEquals(0, new BigDecimal("300.00").compareTo(targetAccount.getBalance()));
            // TRANSFER_OUT reversal: source account credited
            assertEquals(0, new BigDecimal("500.00").compareTo(sourceAccount.getBalance()));

            verify(accountRepository).saveAll(List.of(targetAccount, sourceAccount));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository, times(2)).save(captor.capture());

            List<Transaction> reversals = captor.getAllValues();
            assertEquals(2, reversals.size());

            assertTrue(reversals.stream().allMatch(r -> r.getType() == TransactionType.REVERSAL));
            assertTrue(reversals.stream().anyMatch(r -> r.getReversedTransactionId().equals(transactionInId)));
            assertTrue(reversals.stream().anyMatch(r -> r.getReversedTransactionId().equals(transactionOutId)));

            assertEquals(TransferStatus.REVERSED, transfer.getStatus());
            verify(transferRepository).save(transfer);
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando a transferência já foi estornada")
        void shouldThrowWhenTransferAlreadyReversed() {
            UUID transferId = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");

            UUID transactionInId = UUID.randomUUID();
            UUID transactionOutId = UUID.randomUUID();

            Transaction transactionIn = Transaction.builder()
                    .id(transactionInId)
                    .accountId(targetAccountId)
                    .type(TransactionType.TRANSFER_IN)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transaction transactionOut = Transaction.builder()
                    .id(transactionOutId)
                    .accountId(sourceAccountId)
                    .type(TransactionType.TRANSFER_OUT)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transfer transfer = Transfer.builder()
                    .id(transferId)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .build();

            Account targetAccount = buildAccount(targetAccountId, new BigDecimal("500.00"));
            Account sourceAccount = buildAccount(sourceAccountId, new BigDecimal("300.00"));

            when(transactionRepository.findById(transactionInId)).thenReturn(Optional.of(transactionIn));
            when(transactionRepository.existsByReversedTransactionId(transactionInId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(targetAccountId)).thenReturn(Optional.of(targetAccount));
            when(transferRepository.findById(transferId)).thenReturn(Optional.of(transfer));
            when(accountRepository.findByIdWithLock(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
            when(transactionRepository.findByTransferId(transferId)).thenReturn(List.of(transactionIn, transactionOut));
            when(transactionRepository.existsByReversedTransactionId(transactionOutId)).thenReturn(true);

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transactionService.reverse(transactionInId)
            );

            assertEquals("Esta transferência já foi estornada.", exception.getMessage());
            verify(accountRepository, never()).saveAll(any());
            verify(transactionRepository, never()).save(any(Transaction.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando uma das contas está bloqueada")
        void shouldThrowWhenOneAccountIsBlocked() {
            UUID transferId = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");

            UUID transactionInId = UUID.randomUUID();
            UUID transactionOutId = UUID.randomUUID();

            Transaction transactionIn = Transaction.builder()
                    .id(transactionInId)
                    .accountId(targetAccountId)
                    .type(TransactionType.TRANSFER_IN)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transaction transactionOut = Transaction.builder()
                    .id(transactionOutId)
                    .accountId(sourceAccountId)
                    .type(TransactionType.TRANSFER_OUT)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transfer transfer = Transfer.builder()
                    .id(transferId)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .build();

            // Target account is BLOCKED — debit will throw
            Account targetAccount = buildAccount(targetAccountId, new BigDecimal("500.00"), "BLOCKED");
            Account sourceAccount = buildAccount(sourceAccountId, new BigDecimal("300.00"));

            when(transactionRepository.findById(transactionInId)).thenReturn(Optional.of(transactionIn));
            when(transactionRepository.existsByReversedTransactionId(transactionInId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(targetAccountId)).thenReturn(Optional.of(targetAccount));
            when(transferRepository.findById(transferId)).thenReturn(Optional.of(transfer));
            when(accountRepository.findByIdWithLock(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
            when(transactionRepository.findByTransferId(transferId)).thenReturn(List.of(transactionIn, transactionOut));
            when(transactionRepository.existsByReversedTransactionId(transactionOutId)).thenReturn(false);

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transactionService.reverse(transactionInId)
            );

            assertEquals("A conta está bloqueada ou inativa.", exception.getMessage());
            verify(accountRepository, never()).saveAll(any());
        }

        @Test
        @DisplayName("Deve estornar TRANSFER_OUT: credita conta origem, debita conta destino e registra 2 REVERSALs")
        void shouldReverseTransferOutSuccessfully() {
            UUID transferId = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("200.00");

            UUID transactionOutId = UUID.randomUUID();
            UUID transactionInId = UUID.randomUUID();

            Transaction transactionOut = Transaction.builder()
                    .id(transactionOutId)
                    .accountId(sourceAccountId)
                    .type(TransactionType.TRANSFER_OUT)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transaction transactionIn = Transaction.builder()
                    .id(transactionInId)
                    .accountId(targetAccountId)
                    .type(TransactionType.TRANSFER_IN)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Transfer transfer = Transfer.builder()
                    .id(transferId)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .build();

            Account sourceAccount = buildAccount(sourceAccountId, new BigDecimal("300.00"));
            Account targetAccount = buildAccount(targetAccountId, new BigDecimal("500.00"));

            when(transactionRepository.findById(transactionOutId)).thenReturn(Optional.of(transactionOut));
            when(transactionRepository.existsByReversedTransactionId(transactionOutId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(sourceAccountId)).thenReturn(Optional.of(sourceAccount));
            when(transferRepository.findById(transferId)).thenReturn(Optional.of(transfer));
            when(accountRepository.findByIdWithLock(targetAccountId)).thenReturn(Optional.of(targetAccount));
            when(transactionRepository.findByTransferId(transferId)).thenReturn(List.of(transactionOut, transactionIn));
            when(transactionRepository.existsByReversedTransactionId(transactionInId)).thenReturn(false);
            when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

            transactionService.reverse(transactionOutId);

            // TRANSFER_OUT reversal: source account credited
            assertEquals(0, new BigDecimal("500.00").compareTo(sourceAccount.getBalance()));
            // TRANSFER_IN reversal: target account debited
            assertEquals(0, new BigDecimal("300.00").compareTo(targetAccount.getBalance()));

            verify(accountRepository).saveAll(List.of(sourceAccount, targetAccount));

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository, times(2)).save(captor.capture());

            List<Transaction> reversals = captor.getAllValues();
            assertEquals(2, reversals.size());
            assertTrue(reversals.stream().allMatch(r -> r.getType() == TransactionType.REVERSAL));
            assertTrue(reversals.stream().anyMatch(r -> r.getReversedTransactionId().equals(transactionOutId)));
            assertTrue(reversals.stream().anyMatch(r -> r.getReversedTransactionId().equals(transactionInId)));

            assertEquals(TransferStatus.REVERSED, transfer.getStatus());
            verify(transferRepository).save(transfer);
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando a transferência não for encontrada durante o estorno")
        void shouldThrowWhenTransferNotFoundDuringReversal() {
            UUID transferId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            UUID transactionInId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");

            Transaction transactionIn = Transaction.builder()
                    .id(transactionInId)
                    .accountId(accountId)
                    .type(TransactionType.TRANSFER_IN)
                    .amount(amount)
                    .transferId(transferId)
                    .build();

            Account account = buildAccount(accountId, new BigDecimal("500.00"));

            when(transactionRepository.findById(transactionInId)).thenReturn(Optional.of(transactionIn));
            when(transactionRepository.existsByReversedTransactionId(transactionInId)).thenReturn(false);
            when(accountRepository.findByIdWithLock(accountId)).thenReturn(Optional.of(account));
            when(transferRepository.findById(transferId)).thenReturn(Optional.empty());

            ResourceNotFoundException exception = assertThrows(
                    ResourceNotFoundException.class,
                    () -> transactionService.reverse(transactionInId)
            );

            assertEquals("Transferencia Não encontrada", exception.getMessage());
            verify(accountRepository, never()).saveAll(any());
            verify(transactionRepository, never()).save(any(Transaction.class));
        }
    }
}
