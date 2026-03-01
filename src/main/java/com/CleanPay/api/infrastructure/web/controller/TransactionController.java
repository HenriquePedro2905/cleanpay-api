package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.usecase.TransactionsUseCases;
import com.CleanPay.api.infrastructure.web.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Tag(name = "Transactions", description = "Endpoints para operações sobre transações")
@RequestMapping("transaction")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionsUseCases transactionsUseCases;

    @Operation(
            summary = "Estornar uma transação",
            description = "Cria uma transação do tipo REVERSAL que anula o valor da transação original. "
                    + "A transação original não é modificada nem excluída (RN01 — Imutabilidade do Ledger). "
                    + "Para transferências, ambas as pontas são estornadas e o status do transfer é atualizado para REVERSED."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Estorno realizado com sucesso", content = @Content),
            @ApiResponse(responseCode = "404", description = "Transação original não encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Erro de regra de negócio (ex: transação já estornada, tipo REVERSAL, saldo insuficiente, conta bloqueada)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/reversal")
    public ResponseEntity<Void> reverse(
            @Parameter(description = "ID da transação original a ser estornada", example = "123e4567-e89b-12d3-a456-426614174000")
            @PathVariable UUID id) {

        transactionsUseCases.reverse(id);

        return ResponseEntity.noContent().build();
    }
}
