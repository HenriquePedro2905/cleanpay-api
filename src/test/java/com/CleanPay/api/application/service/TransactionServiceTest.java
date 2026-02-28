package com.CleanPay.api.application.service;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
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

import java.math.BigDecimal;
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

    @InjectMocks
    private TransactionService transactionService;

    private Account buildAccount(UUID id, BigDecimal balance) {
        return Account.builder()
                .id(id)
                .holder_name("Pedro Silva")
                .balance(balance)
                .status("ACTIVE")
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
                    accountId, null, null, org.springframework.data.domain.PageRequest.of(0, 25)
            );

            org.springframework.data.domain.Page<Transaction> mockedPage = mock(org.springframework.data.domain.Page.class);

            when(accountRepository.existByid(accountId)).thenReturn(true);
            when(transactionRepository.findByFilters(accountId, null, null, command.pageable())).thenReturn(mockedPage);

            org.springframework.data.domain.Page<Transaction> result = transactionService.getStatement(command);

            assertEquals(mockedPage, result);
            verify(accountRepository, times(1)).existByid(accountId);
            verify(transactionRepository, times(1)).findByFilters(accountId, null, null, command.pageable());
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException quando a conta não existir")
        void shouldThrowResourceNotFoundExceptionWhenAccountDoesNotExist() {
            UUID accountId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    accountId, null, null, org.springframework.data.domain.PageRequest.of(0, 25)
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
            java.time.OffsetDateTime startDate = java.time.OffsetDateTime.parse("2024-01-01T00:00:00Z");
            java.time.OffsetDateTime endDate = java.time.OffsetDateTime.parse("2023-12-31T23:59:59Z");
            StatementCommand command = new StatementCommand(
                    accountId, startDate, endDate, org.springframework.data.domain.PageRequest.of(0, 25)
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
                    accountId, null, null, org.springframework.data.domain.PageRequest.of(0, 25)
            );

            org.springframework.data.domain.Page<Transaction> emptyPage = org.springframework.data.domain.Page.empty();

            when(accountRepository.existByid(accountId)).thenReturn(true);
            when(transactionRepository.findByFilters(accountId, null, null, command.pageable())).thenReturn(emptyPage);

            org.springframework.data.domain.Page<Transaction> result = transactionService.getStatement(command);

            assertTrue(result.isEmpty());
            assertEquals(0, result.getTotalElements());
        }
    }
}
