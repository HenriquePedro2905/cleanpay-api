package com.CleanPay.api.infrastructure.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Dados necessários para realizar uma transferência P2P")
public record TransferRequest(
        @Schema(description = "ID da conta de origem", example = "a1b2c3d4-e5f6-7890-abcd-ef1234567890")
        UUID sourceAccountId,

        @Schema(description = "ID da conta de destino (deve ser diferente da origem)", example = "b2c3d4e5-f6a7-8901-bcde-f12345678901")
        UUID targetAccountId,

        @Schema(description = "Valor da transferência (deve ser positivo, com precisão de 2 casas decimais)", example = "150.00")
        BigDecimal amount
){}

