package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.application.usecase.dto.TransferCommand;
import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.web.dto.TransferRequest;
import com.CleanPay.api.infrastructure.web.dto.TransferResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransferWebMapperTest {

    private final TransferWebMapper mapper = new TransferWebMapper();

    @Nested
    @DisplayName("toCommand — TransferRequest para TransferCommand")
    class ToCommand {

        @Test
        @DisplayName("Deve mapear todos os campos do TransferRequest para TransferCommand corretamente")
        void shouldMapAllFieldsFromRequestToCommand() {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("250.00");

            TransferRequest request = new TransferRequest(sourceId, targetId, amount);

            TransferCommand result = mapper.toCommand(request);

            assertNotNull(result);
            assertEquals(sourceId, result.sourceId());
            assertEquals(targetId, result.targetId());
            assertEquals(0, amount.compareTo(result.amount()));
        }
    }

    @Nested
    @DisplayName("toResponse — Transfer para TransferResponse")
    class ToResponse {

        @Test
        @DisplayName("Deve mapear todos os campos da Transfer para TransferResponse corretamente")
        void shouldMapAllFieldsFromTransferToResponse() {
            UUID transferId = UUID.randomUUID();
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("150.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transfer transfer = Transfer.builder()
                    .id(transferId)
                    .sourceAccountId(sourceId)
                    .targetAccountId(targetId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .createdAt(createdAt)
                    .build();

            TransferResponse result = mapper.toResponse(transfer);

            assertNotNull(result);
            assertEquals(transferId, result.id());
            assertEquals(sourceId, result.sourceAccountId());
            assertEquals(targetId, result.targetAccountId());
            assertEquals(0, amount.compareTo(result.amount()));
            assertEquals(TransferStatus.COMPLETED, result.status());
            assertEquals(createdAt, result.createdAt());
        }
    }
}
