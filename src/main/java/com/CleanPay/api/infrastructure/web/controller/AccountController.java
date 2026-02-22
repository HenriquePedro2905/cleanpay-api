package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.*;
import com.CleanPay.api.infrastructure.web.mapper.AccountWebMapper;
import com.CleanPay.api.infrastructure.web.mapper.TransactionWebMapper;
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
    private final AccountWebMapper accountWebMapper;
    private final TransactionWebMapper transactionWebMapper;

    @Operation(summary = "Criar uma nova conta", description = "Cria uma nova conta com o nome do titular fornecido.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Conta criada com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = AccountResponse.class))),
            @ApiResponse(responseCode = "400", description = "Dados da requisição inválidos", content = @Content)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@RequestBody AccountRequest request) {
        Account createdAccount = accountUseCases.create(accountWebMapper.toDomain(request));

        return accountWebMapper.toResponse(createdAccount);
    }

    @Operation(summary = "Consultar saldo", description = "Retorna o saldo atual de uma conta específica usando seu ID.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Saldo retornado com sucesso", content = @Content(mediaType = "application/json", schema = @Schema(implementation = BalanceResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content)
    })
    @GetMapping("/{id}/balance")
    public BalanceResponse getBalance(@PathVariable UUID id) {
        BigDecimal balance = accountUseCases.getBalance(id);

        return accountWebMapper.toBalanceResponse(id, balance);

    }

    @Operation(summary = "Realizar depósito", description = "Adiciona fundos a uma conta existente. Uma transação do tipo DEPOSIT é registrada no Ledger com o saldo resultante.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Depósito realizado com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Erro de regra de negócio (ex: conta bloqueada, valor inválido)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse deposit(@PathVariable UUID id, @RequestBody DepositRequest request) {
        Transaction depositTransaction = accountUseCases.deposit(id, transactionWebMapper.toAmount(request));

        return transactionWebMapper.toResponse(depositTransaction);
    }

    @Operation(summary = "Realizar saque", description = "Remove fundos de uma conta existente. Valida o saldo antes de autorizar a operação. Uma transação do tipo WITHDRAWAL é registrada no Ledger com o saldo resultante.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Saque realizado com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "422", description = "Erro de regra de negócio (ex: saldo insuficiente, conta bloqueada, valor inválido)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse withdraw(@PathVariable UUID id, @RequestBody WithdrawRequest request) {
        Transaction withdrawTransaction = accountUseCases.withdraw(id, transactionWebMapper.toAmount(request));

        return transactionWebMapper.toResponse(withdrawTransaction);
    }

}
