package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionPersistenceMapperTest {

    private final TransactionPersistenceMapper mapper = new TransactionPersistenceMapper();

    @Nested
    @DisplayName("toDomain — JpaEntity para Transaction")
    class ToDomain {

        @Test
        @DisplayName("Deve mapear todos os campos da JpaEntity para o domínio corretamente")
        void shouldMapAllFieldsFromJpaEntityToDomain() {
            UUID id = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            UUID transferId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("350.50");
            OffsetDateTime createdAt = OffsetDateTime.now();

            TransactionJpaEntity entity = TransactionJpaEntity.builder()
                    .id(id)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .transferId(transferId)
                    .description("Depósito")
                    .createdAt(createdAt)
                    .build();

            Transaction result = mapper.toDomain(entity);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.DEPOSIT, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balanceAfter.compareTo(result.getBalanceAfter()));
            assertEquals(transferId, result.getTransferId());
            assertEquals("Depósito", result.getDescription());
            assertEquals(createdAt, result.getCreatedAt());
        }

        @Test
        @DisplayName("Deve mapear JpaEntity WITHDRAWAL para o domínio corretamente")
        void shouldMapWithdrawalJpaEntityToDomain() {
            UUID id = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("150.00");
            BigDecimal balanceAfter = new BigDecimal("200.50");
            OffsetDateTime createdAt = OffsetDateTime.now();

            TransactionJpaEntity entity = TransactionJpaEntity.builder()
                    .id(id)
                    .accountId(accountId)
                    .type(TransactionType.WITHDRAWAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .description("Saque")
                    .createdAt(createdAt)
                    .build();

            Transaction result = mapper.toDomain(entity);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.WITHDRAWAL, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balanceAfter.compareTo(result.getBalanceAfter()));
            assertEquals("Saque", result.getDescription());
            assertEquals(createdAt, result.getCreatedAt());
        }

        @Test
        @DisplayName("Deve retornar null quando JpaEntity for null")
        void shouldReturnNullWhenJpaEntityIsNull() {
            Transaction result = mapper.toDomain(null);

            assertNull(result);
        }

        @Test
        @DisplayName("Deve mapear JpaEntity REVERSAL com reversedTransactionId para o domínio corretamente")
        void shouldMapReversalJpaEntityToDomain() {
            UUID id = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            UUID reversedTransactionId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("200.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            TransactionJpaEntity entity = TransactionJpaEntity.builder()
                    .id(id)
                    .accountId(accountId)
                    .type(TransactionType.REVERSAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .reversedTransactionId(reversedTransactionId)
                    .description("Estorno")
                    .createdAt(createdAt)
                    .build();

            Transaction result = mapper.toDomain(entity);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.REVERSAL, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balanceAfter.compareTo(result.getBalanceAfter()));
            assertEquals(reversedTransactionId, result.getReversedTransactionId());
            assertNull(result.getTransferId());
            assertEquals("Estorno", result.getDescription());
            assertEquals(createdAt, result.getCreatedAt());
        }
    }

    @Nested
    @DisplayName("toJpa — Transaction para JpaEntity")
    class ToJpa {

        @Test
        @DisplayName("Deve mapear todos os campos do domínio para a JpaEntity corretamente")
        void shouldMapAllFieldsFromDomainToJpaEntity() {
            UUID id = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            UUID transferId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("200.00");
            BigDecimal balanceAfter = new BigDecimal("700.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(id)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .transferId(transferId)
                    .description("Depósito")
                    .createdAt(createdAt)
                    .build();

            TransactionJpaEntity result = mapper.toJpa(transaction);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.DEPOSIT, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balanceAfter.compareTo(result.getBalanceAfter()));
            assertEquals(transferId, result.getTransferId());
            assertEquals("Depósito", result.getDescription());
            assertEquals(createdAt, result.getCreatedAt());
        }

        @Test
        @DisplayName("Deve mapear Transaction WITHDRAWAL para JpaEntity corretamente")
        void shouldMapWithdrawalTransactionToJpaEntity() {
            UUID id = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("75.00");
            BigDecimal balanceAfter = new BigDecimal("425.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(id)
                    .accountId(accountId)
                    .type(TransactionType.WITHDRAWAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .description("Saque")
                    .createdAt(createdAt)
                    .build();

            TransactionJpaEntity result = mapper.toJpa(transaction);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.WITHDRAWAL, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balanceAfter.compareTo(result.getBalanceAfter()));
            assertEquals("Saque", result.getDescription());
            assertEquals(createdAt, result.getCreatedAt());
        }

        @Test
        @DisplayName("Deve retornar null quando Transaction for null")
        void shouldReturnNullWhenTransactionIsNull() {
            TransactionJpaEntity result = mapper.toJpa(null);

            assertNull(result);
        }

        @Test
        @DisplayName("Deve mapear Transaction REVERSAL com reversedTransactionId para JpaEntity corretamente")
        void shouldMapReversalTransactionToJpaEntity() {
            UUID id = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            UUID reversedTransactionId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("200.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(id)
                    .accountId(accountId)
                    .type(TransactionType.REVERSAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .reversedTransactionId(reversedTransactionId)
                    .description("Estorno")
                    .createdAt(createdAt)
                    .build();

            TransactionJpaEntity result = mapper.toJpa(transaction);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(accountId, result.getAccountId());
            assertEquals(TransactionType.REVERSAL, result.getType());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(0, balanceAfter.compareTo(result.getBalanceAfter()));
            assertEquals(reversedTransactionId, result.getReversedTransactionId());
            assertNull(result.getTransferId());
            assertEquals("Estorno", result.getDescription());
            assertEquals(createdAt, result.getCreatedAt());
        }
    }
}
