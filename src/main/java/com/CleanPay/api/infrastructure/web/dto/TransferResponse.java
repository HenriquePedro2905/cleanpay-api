package com.CleanPay.api.infrastructure.web.dto;

import com.CleanPay.api.domain.enums.TransferStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Schema(description = "Dados da transferência realizada")
public record TransferResponse (
        @Schema(description = "ID único da transferência", example = "c3d4e5f6-a7b8-9012-cdef-123456789012")
        UUID id,

        @Schema(description = "ID da conta de origem", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        UUID sourceAccountId,

        @Schema(description = "ID da conta de destino", example = "b2c3d4e5-f6a7-8901-bcde-f12345678901")
        UUID targetAccountId,

        @Schema(description = "Valor transferido", example = "150.00")
        BigDecimal amount,

        @Schema(description = "Status da transferência", example = "COMPLETED")
        TransferStatus status,

        @Schema(description = "Data/hora de criação da transferência", example = "2026-02-24T10:30:00-03:00")
        OffsetDateTime createdAt
){}

