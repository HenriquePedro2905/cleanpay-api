package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.usecase.TransferUseCases;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.web.dto.ErrorResponse;
import com.CleanPay.api.infrastructure.web.dto.TransferRequest;
import com.CleanPay.api.infrastructure.web.dto.TransferResponse;
import com.CleanPay.api.infrastructure.web.mapper.TransferWebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Transfers", description = "Endpoints para transferências entre contas (P2P)")
@RequestMapping("transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferUseCases transferUseCases;
    private final TransferWebMapper transferWebMapper;

    @Operation(
            summary = "Realizar transferência P2P",
            description = "Transfere fundos entre duas contas. A operação é atômica: debita a conta de origem (TRANSFER_OUT) "
                    + "e credita a conta de destino (TRANSFER_IN). Se qualquer etapa falhar, toda a operação sofre rollback."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Transferência realizada com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransferResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta de origem ou destino não encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Erro de regra de negócio (ex: saldo insuficiente, conta bloqueada, mesma conta origem/destino, valor inválido)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public TransferResponse create(@RequestBody TransferRequest request) {
        Transfer transfer = transferUseCases.create(transferWebMapper.toCommand(request));

        return transferWebMapper.toResponse(transfer);
    }
}
