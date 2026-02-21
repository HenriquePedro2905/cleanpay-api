package com.CleanPay.api.infrastructure.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Objeto de requisição para criação de uma nova conta")
public record AccountRequest(
        @Schema(description = "Nome do titular da conta", example = "João da Silva", requiredMode = Schema.RequiredMode.REQUIRED)
        String holderName
) {
}
