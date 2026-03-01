package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.application.usecase.dto.DepositCommand;
import com.CleanPay.api.application.usecase.dto.WithdrawCommand;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.DepositRequest;
import com.CleanPay.api.infrastructure.web.dto.TransactionResponse;
import com.CleanPay.api.infrastructure.web.dto.WithdrawRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionWebMapperTest {

    private final TransactionWebMapper mapper = new TransactionWebMapper();

    @Nested
    @DisplayName("toDepositCommand — DepositRequest para DepositCommand")
    class ToDepositCommand {

        @Test
        @DisplayName("Deve extrair amount do DepositRequest corretamente")
        void shouldExtractAmountFromDepositRequest() {
            UUID id = UUID.randomUUID();
            UUID idempotencyKey = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("150.75");
            DepositRequest request = new DepositRequest(amount);

            DepositCommand result = mapper.toDepositCommand(id, request, idempotencyKey);

            assertEquals(id, result.id());
            assertEquals(amount, result.amount());
            assertEquals(idempotencyKey, result.idempotencyKey());
        }
    }

    @Nested
    @DisplayName("toWithDrawCommand — WithdrawRequest para WithdrawCommand")
    class ToWithDrawCommand {

        @Test
        @DisplayName("Deve extrair amount do WithdrawRequest corretamente")
        void shouldExtractAmountFromWithdrawRequest() {
            UUID id = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("250.00");
            WithdrawRequest request = new WithdrawRequest(amount);

            WithdrawCommand result = mapper.toWithDrawCommand(id, request);

            assertEquals(id, result.id());
            assertEquals(amount, result.amount());
        }
    }

    @Nested
    @DisplayName("toResponse — Transaction para TransactionResponse")
    class ToResponse {

        @Test
        @DisplayName("Deve mapear todos os campos da Transaction DEPOSIT para TransactionResponse")
        void shouldMapAllFieldsToTransactionResponse() {
            UUID transactionId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("200.00");
            BigDecimal balanceAfter = new BigDecimal("500.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .description("Depósito")
                    .createdAt(createdAt)
                    .build();

            TransactionResponse result = mapper.toResponse(transaction);

            assertNotNull(result);
            assertEquals(transactionId, result.transactionId());
            assertEquals(0, amount.compareTo(result.amount()));
            assertEquals(0, balanceAfter.compareTo(result.balanceAfter()));
            assertEquals(TransactionType.DEPOSIT, result.type());
            assertEquals(createdAt, result.createdAt());
        }

        @Test
        @DisplayName("Deve mapear todos os campos da Transaction WITHDRAWAL para TransactionResponse")
        void shouldMapWithdrawalTransactionToResponse() {
            UUID transactionId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("400.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.WITHDRAWAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .description("Saque")
                    .createdAt(createdAt)
                    .build();

            TransactionResponse result = mapper.toResponse(transaction);

            assertNotNull(result);
            assertEquals(transactionId, result.transactionId());
            assertEquals(0, amount.compareTo(result.amount()));
            assertEquals(0, balanceAfter.compareTo(result.balanceAfter()));
            assertEquals(TransactionType.WITHDRAWAL, result.type());
            assertEquals(createdAt, result.createdAt());
        }

        @Test
        @DisplayName("Deve mapear todos os campos da Transaction REVERSAL para TransactionResponse")
        void shouldMapReversalTransactionToResponse() {
            UUID transactionId = UUID.randomUUID();
            UUID accountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("200.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.REVERSAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .description("Estorno")
                    .createdAt(createdAt)
                    .build();

            TransactionResponse result = mapper.toResponse(transaction);

            assertNotNull(result);
            assertEquals(transactionId, result.transactionId());
            assertEquals(0, amount.compareTo(result.amount()));
            assertEquals(0, balanceAfter.compareTo(result.balanceAfter()));
            assertEquals(TransactionType.REVERSAL, result.type());
            assertEquals("Estorno", result.description());
            assertEquals(createdAt, result.createdAt());
        }
    }

    @Nested
    @DisplayName("toStatementCommand — Parameters para StatementCommand")
    class ToStatementCommand {

        @Test
        @DisplayName("Deve mapear corretamente com todos os parâmetros presentes")
        void shouldMapToStatementCommandCorrectlyWithAllParameters() {
            UUID id = UUID.randomUUID();
            java.time.LocalDate startDate = java.time.LocalDate.of(2023, 1, 1);
            java.time.LocalDate endDate = java.time.LocalDate.of(2023, 12, 31);
            int page = 0;
            int size = 10;

            StatementCommand result = mapper.toStatementCommand(id, startDate, endDate, page, size);

            assertEquals(id, result.accountId());
            assertEquals(java.time.OffsetDateTime.parse("2023-01-01T00:00:00Z"), result.startDate());
            assertEquals(java.time.OffsetDateTime.parse("2023-12-31T23:59:59.999999999Z"), result.endDate());
            assertEquals(page, result.pageable().getPageNumber());
            assertEquals(size, result.pageable().getPageSize());
        }

        @Test
        @DisplayName("Deve mapear corretamente quando as datas são nulas")
        void shouldMapToStatementCommandCorrectlyWithNullDates() {
            UUID id = UUID.randomUUID();
            int page = 1;
            int size = 50;

            StatementCommand result = mapper.toStatementCommand(id, null, null, page, size);

            assertEquals(id, result.accountId());
            assertNull(result.startDate());
            assertNull(result.endDate());
            assertEquals(page, result.pageable().getPageNumber());
            assertEquals(size, result.pageable().getPageSize());
        }
    }
}
