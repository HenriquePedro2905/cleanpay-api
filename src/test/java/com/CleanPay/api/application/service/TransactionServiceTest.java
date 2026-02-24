package com.CleanPay.api.application.service;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.TransactionRepository;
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
}
