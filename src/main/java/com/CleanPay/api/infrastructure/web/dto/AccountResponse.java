package com.CleanPay.api.infrastructure.web.dto;

import com.CleanPay.api.domain.enums.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Objeto de resposta representando uma conta")
public record AccountResponse(
        @Schema(description = "ID único da conta", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id,
        @Schema(description = "Nome do titular da conta", example = "João da Silva")
        String holderName,
        @Schema(description = "Saldo atual da conta", example = "100.50")
        BigDecimal balance,
        @Schema(description = "Status atual da conta", example = "ACTIVE")
        AccountStatus status
) {}
