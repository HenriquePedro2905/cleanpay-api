package com.CleanPay.api.infrastructure.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Objeto de resposta contendo o saldo da conta")
public record BalanceResponse(
        @Schema(description = "ID único da conta", example = "123e4567-e89b-12d3-a456-426614174000")
        UUID id, 
        @Schema(description = "Saldo atual da conta", example = "100.50")
        BigDecimal balance
) {}
