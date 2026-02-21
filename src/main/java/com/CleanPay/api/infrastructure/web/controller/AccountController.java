package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.web.dto.AccountRequest;
import com.CleanPay.api.infrastructure.web.dto.AccountResponse;
import com.CleanPay.api.infrastructure.web.dto.BalanceResponse;
import com.CleanPay.api.infrastructure.web.mapper.AccountWebMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.math.BigDecimal;
import java.util.UUID;

@RestController()
@Tag(name = "Accounts", description = "Endpoints para gerenciamento de contas")
@RequestMapping("accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountUseCases accountUseCases;
    private final AccountWebMapper mapper;

    @Operation(summary = "Criar uma nova conta", description = "Cria uma nova conta com o nome do titular fornecido.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Conta criada com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AccountResponse.class))),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos", content = @Content)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@RequestBody AccountRequest request) {
        Account createdAccount = accountUseCases.create(mapper.toDomain(request));

        return mapper.toResponse(createdAccount);
    }

    @Operation(summary = "Consultar saldo", description = "Retorna o saldo atual de uma conta específica usando seu ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Saldo retornado com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = BalanceResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content)
    })
    @GetMapping("/{id}/balance")
    public BalanceResponse getBalance(@PathVariable UUID id) {
        BigDecimal balance = accountUseCases.getBalance(id);

        return mapper.toBalanceResponse(id, balance);

    }

}
