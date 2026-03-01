package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.service.IdempotencyService;
import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.application.usecase.TransactionsUseCases;
import com.CleanPay.api.application.usecase.dto.PageResponse;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.*;
import com.CleanPay.api.infrastructure.web.mapper.AccountWebMapper;
import com.CleanPay.api.infrastructure.web.mapper.TransactionWebMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@RestController()
@Tag(name = "Accounts", description = "Endpoints para gerenciamento de contas")
@RequestMapping("accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountUseCases accountUseCases;
    private final TransactionsUseCases transactionsUseCases;
    private final AccountWebMapper accountWebMapper;
    private final TransactionWebMapper transactionWebMapper;
    private final IdempotencyService idempotencyService;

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
            @ApiResponse(responseCode = "409", description = "Conflito de idempotência (Requisição já processada)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "422", description = "Erro de regra de negócio (ex: conta bloqueada, valor inválido)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse deposit(
            @Parameter(description = "Chave de idempotência (UUID) para evitar processamento duplicado", example = "123e4567-e89b-12d3-a456-426614174000")
            @RequestHeader(value = "X-Idempotency-Key", required = false) UUID idempotencyKey,
            @PathVariable UUID id,
            @RequestBody DepositRequest request) {

        idempotencyService.checkAndLock(idempotencyKey, TransactionType.DEPOSIT);

        Transaction depositTransaction = accountUseCases.deposit(transactionWebMapper.toDepositCommand(id, request, idempotencyKey));

        TransactionResponse response = transactionWebMapper.toResponse(depositTransaction);

        idempotencyService.saveResult(idempotencyKey, response.transactionId(), response,201);

        return response;
    }

    @Operation(summary = "Realizar saque", description = "Remove fundos de uma conta existente. Valida o saldo antes de autorizar a operação. Uma transação do tipo WITHDRAWAL é registrada no Ledger com o saldo resultante.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Saque realizado com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflito de idempotência (Requisição já processada)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "422", description = "Erro de regra de negócio (ex: saldo insuficiente, conta bloqueada, valor inválido)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{id}/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse withdraw(
            @Parameter(description = "Chave de idempotência (UUID) para evitar processamento duplicado", example = "123e4567-e89b-12d3-a456-426614174000")
            @RequestHeader(value = "X-Idempotency-Key", required = false) UUID idempotencyKey,
            @PathVariable UUID id,
            @RequestBody WithdrawRequest request) {

        idempotencyService.checkAndLock(idempotencyKey, TransactionType.WITHDRAWAL);

        Transaction withdrawTransaction = accountUseCases.withdraw(transactionWebMapper.toWithDrawCommand(id, request));

        TransactionResponse response = transactionWebMapper.toResponse(withdrawTransaction);

        idempotencyService.saveResult(idempotencyKey, response.transactionId(), response,201);

        return response;
    }

    @Operation(summary = "Consultar extrato de transações", description = "Retorna o histórico paginado de transações da conta, com suporte a filtros de data.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Extrato retornado com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = PageResponse.class))),
            @ApiResponse(responseCode = "400", description = "Parâmetros de busca inválidos",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{id}/statements")
    public PageResponse<TransactionResponse> getStatements(
            @Parameter(description = "ID da conta", example = "123e4567-e89b-12d3-a456-426614174000") @PathVariable UUID id,
            @Parameter(description = "Data inicial para filtro (ISO-8601)", example = "2023-01-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @Parameter(description = "Data final para filtro (ISO-8601)", example = "2023-12-31") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @Parameter(description = "Número da página (0-indexed)", example = "0") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Quantidade de itens por página", example = "25") @RequestParam(defaultValue = "25") int size
            ) {

        Page<Transaction> transactions = transactionsUseCases.getStatement(
                transactionWebMapper.toStatementCommand(id, startDate, endDate, page, size));

        PageResponse response = PageResponse.from(transactions.map(transactionWebMapper::toResponse));

        return response;
    }

    @Operation(summary = "Bloquear conta", description = "Altera o status da conta para BLOCKED. Uma conta bloqueada não pode realizar nem receber operações financeiras.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Conta bloqueada com sucesso (ou já estava bloqueada)"),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content)
    })
    @PatchMapping("{id}/block")
    public ResponseEntity<Void> blockAccount(@PathVariable UUID id) {
        accountUseCases.blockAccount(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desbloquear/Ativar conta", description = "Altera o status da conta para ACTIVE. A conta volta a poder realizar e receber operações financeiras.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Conta ativada com sucesso (ou já estava ativa)"),
            @ApiResponse(responseCode = "404", description = "Conta não encontrada", content = @Content)
    })
    @PatchMapping("{id}/activate")
    public ResponseEntity<Void> activateAccount(@PathVariable UUID id) {
        accountUseCases.activateAccount(id);
        return ResponseEntity.noContent().build();
    }
}
