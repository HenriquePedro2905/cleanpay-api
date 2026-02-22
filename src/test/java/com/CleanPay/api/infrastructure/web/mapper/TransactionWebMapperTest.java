package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.DepositRequest;
import com.CleanPay.api.infrastructure.web.dto.TransactionResponse;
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
    @DisplayName("toAmount — DepositRequest para BigDecimal")
    class ToAmount {

        @Test
        @DisplayName("Deve extrair amount do DepositRequest corretamente")
        void shouldExtractAmountFromDepositRequest() {
            BigDecimal amount = new BigDecimal("150.75");
            DepositRequest request = new DepositRequest(amount);

            BigDecimal result = mapper.toAmount(request);

            assertEquals(0, amount.compareTo(result));
        }
    }

    @Nested
    @DisplayName("toResponse — Transaction para TransactionResponse")
    class ToResponse {

        @Test
        @DisplayName("Deve mapear todos os campos da Transaction para TransactionResponse")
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
    }
}
