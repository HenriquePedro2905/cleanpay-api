package com.CleanPay.api.domain.model;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {

    private Account buildAccount(BigDecimal balance, String status) {
        return Account.builder()
                .id(UUID.randomUUID())
                .holder_name("Pedro Silva")
                .balance(balance)
                .status(status)
                .build();
    }

    @Nested
    @DisplayName("credit — Crédito em conta")
    class Credit {

        @Test
        @DisplayName("Deve creditar valor em conta com saldo zero")
        void shouldCreditAmountToAccountWithZeroBalance() {
            Account account = buildAccount(BigDecimal.ZERO, "ACTIVE");

            account.credit(new BigDecimal("100.00"));

            assertEquals(0, new BigDecimal("100.00").compareTo(account.getBalance()));
        }

        @Test
        @DisplayName("Deve creditar valor em conta com saldo pré-existente")
        void shouldCreditAmountToAccountWithExistingBalance() {
            Account account = buildAccount(new BigDecimal("250.50"), "ACTIVE");

            account.credit(new BigDecimal("100.00"));

            assertEquals(0, new BigDecimal("350.50").compareTo(account.getBalance()));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for zero")
        void shouldThrowWhenAmountIsZero() {
            Account account = buildAccount(BigDecimal.ZERO, "ACTIVE");

            BusinessException ex = assertThrows(
                    BusinessException.class,
                    () -> account.credit(BigDecimal.ZERO)
            );

            assertEquals("O valor do depósito deve ser maior que zero.", ex.getMessage());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for negativo")
        void shouldThrowWhenAmountIsNegative() {
            Account account = buildAccount(BigDecimal.ZERO, "ACTIVE");

            BusinessException ex = assertThrows(
                    BusinessException.class,
                    () -> account.credit(new BigDecimal("-50.00"))
            );

            assertEquals("O valor do depósito deve ser maior que zero.", ex.getMessage());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando conta estiver bloqueada")
        void shouldThrowWhenAccountIsBlocked() {
            Account account = buildAccount(new BigDecimal("100.00"), "BLOCKED");

            BusinessException ex = assertThrows(
                    BusinessException.class,
                    () -> account.credit(new BigDecimal("50.00"))
            );

            assertEquals("A conta está bloqueada ou inativa.", ex.getMessage());
        }
    }

    @Nested
    @DisplayName("debit — Débito em conta")
    class Debit {

        @Test
        @DisplayName("Deve debitar valor menor que o saldo disponível")
        void shouldDebitAmountLessThanBalance() {
            Account account = buildAccount(new BigDecimal("500.00"), "ACTIVE");

            account.debit(new BigDecimal("200.00"));

            assertEquals(0, new BigDecimal("300.00").compareTo(account.getBalance()));
        }

        @Test
        @DisplayName("Deve debitar valor exatamente igual ao saldo, zerando a conta")
        void shouldDebitExactBalanceResultingInZero() {
            Account account = buildAccount(new BigDecimal("100.00"), "ACTIVE");

            account.debit(new BigDecimal("100.00"));

            assertEquals(0, BigDecimal.ZERO.compareTo(account.getBalance()));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for zero")
        void shouldThrowWhenAmountIsZero() {
            Account account = buildAccount(new BigDecimal("100.00"), "ACTIVE");

            BusinessException ex = assertThrows(
                    BusinessException.class,
                    () -> account.debit(BigDecimal.ZERO)
            );

            assertEquals("O valor do débito deve ser maior que zero", ex.getMessage());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando valor for negativo")
        void shouldThrowWhenAmountIsNegative() {
            Account account = buildAccount(new BigDecimal("100.00"), "ACTIVE");

            BusinessException ex = assertThrows(
                    BusinessException.class,
                    () -> account.debit(new BigDecimal("-50.00"))
            );

            assertEquals("O valor do débito deve ser maior que zero", ex.getMessage());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando conta estiver bloqueada")
        void shouldThrowWhenAccountIsBlocked() {
            Account account = buildAccount(new BigDecimal("100.00"), "BLOCKED");

            BusinessException ex = assertThrows(
                    BusinessException.class,
                    () -> account.debit(new BigDecimal("50.00"))
            );

            assertEquals("A conta está bloqueada ou inativa.", ex.getMessage());
        }
    }

    @Nested
    @DisplayName("createTransaction — Criar transação de depósito")
    class CreateTransaction {

        @Test
        @DisplayName("Deve criar transação DEPOSIT com balanceAfter correto")
        void shouldCreateDepositTransactionWithCorrectBalanceAfter() {
            Account account = buildAccount(new BigDecimal("200.00"), "ACTIVE");
            account.credit(new BigDecimal("50.00"));

            Transaction transaction = account.createTransaction(
                    new BigDecimal("50.00"),
                    TransactionType.DEPOSIT,
                    "Depósito"
            );

            assertNotNull(transaction);
            assertEquals(account.getId(), transaction.getAccountId());
            assertEquals(TransactionType.DEPOSIT, transaction.getType());
            assertEquals(0, new BigDecimal("50.00").compareTo(transaction.getAmount()));
            assertEquals(0, new BigDecimal("250.00").compareTo(transaction.getBalanceAfter()));
            assertEquals("Depósito", transaction.getDescription());
        }
    }

    @Nested
    @DisplayName("createTransaction — Criar transação de saque")
    class CreateWithdrawalTransaction {

        @Test
        @DisplayName("Deve criar transação WITHDRAWAL com balanceAfter correto")
        void shouldCreateWithdrawalTransactionWithCorrectBalanceAfter() {
            Account account = buildAccount(new BigDecimal("500.00"), "ACTIVE");
            account.debit(new BigDecimal("150.00"));

            Transaction transaction = account.createTransaction(
                    new BigDecimal("150.00"),
                    TransactionType.WITHDRAWAL,
                    "Saque"
            );

            assertNotNull(transaction);
            assertEquals(account.getId(), transaction.getAccountId());
            assertEquals(TransactionType.WITHDRAWAL, transaction.getType());
            assertEquals(0, new BigDecimal("150.00").compareTo(transaction.getAmount()));
            assertEquals(0, new BigDecimal("350.00").compareTo(transaction.getBalanceAfter()));
            assertEquals("Saque", transaction.getDescription());
        }
    }
}
