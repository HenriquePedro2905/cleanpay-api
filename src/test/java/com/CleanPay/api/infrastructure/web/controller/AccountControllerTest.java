package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.exception.IdempotencyConflictException;
import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.AccountResponse;
import com.CleanPay.api.infrastructure.web.dto.BalanceResponse;
import com.CleanPay.api.infrastructure.web.dto.DepositRequest;
import com.CleanPay.api.infrastructure.web.dto.TransactionResponse;
import com.CleanPay.api.infrastructure.web.dto.WithdrawRequest;
import com.CleanPay.api.infrastructure.web.exception.GlobalExceptionHandler;
import com.CleanPay.api.infrastructure.web.mapper.AccountWebMapper;
import com.CleanPay.api.infrastructure.web.mapper.TransactionWebMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import com.CleanPay.api.application.service.IdempotencyService;
import com.CleanPay.api.application.usecase.dto.DepositCommand;
import com.CleanPay.api.application.usecase.dto.WithdrawCommand;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import(GlobalExceptionHandler.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountUseCases accountUseCases;

    @MockitoBean
    private AccountWebMapper mapper;

    @MockitoBean
    private TransactionWebMapper transactionWebMapper;

    @MockitoBean
    private IdempotencyService idempotencyService;

    @Nested
    @DisplayName("POST /accounts")
    class CreateAccount {

        @Test
        @DisplayName("Deve retornar 201 Created ao criar conta com dados válidos")
        void shouldReturn201WhenCreatingAccountWithValidData() throws Exception {
            String holderName = "Pedro Silva";
            UUID generatedId = UUID.randomUUID();

            Account createdAccount = Account.builder()
                    .id(generatedId)
                    .holder_name(holderName)
                    .balance(BigDecimal.ZERO)
                    .status("ACTIVE")
                    .build();

            AccountResponse response = new AccountResponse(generatedId, holderName, BigDecimal.ZERO, "ACTIVE");

            when(mapper.toDomain(any())).thenReturn(holderName);
            when(accountUseCases.create(holderName)).thenReturn(createdAccount);
            when(mapper.toResponse(createdAccount)).thenReturn(response);

            mockMvc.perform(post("/accounts")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"holderName\": \"Pedro Silva\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(generatedId.toString()))
                    .andExpect(jsonPath("$.holderName").value(holderName))
                    .andExpect(jsonPath("$.balance").value(0))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));
        }
    }

    @Nested
    @DisplayName("GET /accounts/{id}/balance")
    class GetBalance {

        @Test
        @DisplayName("Deve retornar 200 OK com saldo da conta existente")
        void shouldReturn200WithBalanceForExistingAccount() throws Exception {
            UUID accountId = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("250.50");
            BalanceResponse balanceResponse = new BalanceResponse(accountId, balance);

            when(accountUseCases.getBalance(accountId)).thenReturn(balance);
            when(mapper.toBalanceResponse(eq(accountId), eq(balance))).thenReturn(balanceResponse);

            mockMvc.perform(get("/accounts/{id}/balance", accountId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(accountId.toString()))
                    .andExpect(jsonPath("$.balance").value(250.50));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found para conta inexistente")
        void shouldReturn404WhenAccountNotFound() throws Exception {
            UUID invalidId = UUID.randomUUID();

            when(accountUseCases.getBalance(invalidId))
                    .thenThrow(new ResourceNotFoundException("Conta"));

            mockMvc.perform(get("/accounts/{id}/balance", invalidId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }
    }

    @Nested
    @DisplayName("POST /accounts/{id}/deposit")
    class Deposit {

        @Test
        @DisplayName("Deve retornar 201 Created com TransactionResponse ao depositar com sucesso")
        void shouldReturn201WithTransactionResponse() throws Exception {
            UUID accountId = UUID.randomUUID();
            UUID transactionId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("100.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.DEPOSIT)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .createdAt(createdAt)
                    .build();

            TransactionResponse response = new TransactionResponse(
                    transactionId, amount, balanceAfter, TransactionType.DEPOSIT, createdAt
            );

            DepositCommand command = new DepositCommand(accountId, amount, UUID.randomUUID());
            when(transactionWebMapper.toDepositCommand(eq(accountId), any(DepositRequest.class), any())).thenReturn(command);
            when(accountUseCases.deposit(command)).thenReturn(transaction);
            when(transactionWebMapper.toResponse(transaction)).thenReturn(response);

            mockMvc.perform(post("/accounts/{id}/deposit", accountId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 100.00}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.transactionId").value(transactionId.toString()))
                    .andExpect(jsonPath("$.amount").value(100.00))
                    .andExpect(jsonPath("$.balanceAfter").value(100.00))
                    .andExpect(jsonPath("$.type").value("DEPOSIT"));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found para conta inexistente")
        void shouldReturn404WhenAccountNotFound() throws Exception {
            UUID invalidId = UUID.randomUUID();

            when(transactionWebMapper.toDepositCommand(eq(invalidId), any(DepositRequest.class), any())).thenReturn(new DepositCommand(invalidId, new BigDecimal("100.00"), UUID.randomUUID()));
            when(accountUseCases.deposit(any(DepositCommand.class)))
                    .thenThrow(new ResourceNotFoundException("Conta"));

            mockMvc.perform(post("/accounts/{id}/deposit", invalidId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 100.00}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }

        @Test
        @DisplayName("Deve retornar 422 quando valor for inválido")
        void shouldReturn422WhenAmountIsInvalid() throws Exception {
            UUID accountId = UUID.randomUUID();

            when(transactionWebMapper.toDepositCommand(eq(accountId), any(DepositRequest.class), any())).thenReturn(new DepositCommand(accountId, BigDecimal.ZERO, UUID.randomUUID()));
            when(accountUseCases.deposit(any(DepositCommand.class)))
                    .thenThrow(new BusinessException("O valor do depósito deve ser maior que zero."));

            mockMvc.perform(post("/accounts/{id}/deposit", accountId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 0}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("O valor do depósito deve ser maior que zero."));
        }

        @Test
        @DisplayName("Deve retornar 422 quando conta estiver bloqueada")
        void shouldReturn422WhenAccountIsBlocked() throws Exception {
            UUID accountId = UUID.randomUUID();

            when(transactionWebMapper.toDepositCommand(eq(accountId), any(DepositRequest.class), any())).thenReturn(new DepositCommand(accountId, new BigDecimal("50.00"), UUID.randomUUID()));
            when(accountUseCases.deposit(any(DepositCommand.class)))
                    .thenThrow(new BusinessException("A conta está bloqueada ou inativa."));

            mockMvc.perform(post("/accounts/{id}/deposit", accountId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 50.00}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("A conta está bloqueada ou inativa."));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando idempotency key já foi processada no depósito")
        void shouldReturn409WhenIdempotencyKeyAlreadyProcessed() throws Exception {
            UUID accountId = UUID.randomUUID();
            UUID idempotencyKey = UUID.randomUUID();
            String originalResponse = "{\"transactionId\":\"" + UUID.randomUUID() + "\",\"amount\":100.00,\"balanceAfter\":100.00,\"type\":\"DEPOSIT\",\"createdAt\":\"2024-01-01T10:00:00Z\"}";

            when(transactionWebMapper.toDepositCommand(eq(accountId), any(DepositRequest.class), any())).thenReturn(new DepositCommand(accountId, new BigDecimal("100.00"), UUID.randomUUID()));
            doThrow(new IdempotencyConflictException(new com.fasterxml.jackson.databind.ObjectMapper().readTree(originalResponse)))
                    .when(idempotencyService).checkAndLock(idempotencyKey, TransactionType.DEPOSIT);

            mockMvc.perform(post("/accounts/{id}/deposit", accountId)
                            .header("X-Idempotency-Key", idempotencyKey.toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 100.00}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.transactionId").exists())
                    .andExpect(jsonPath("$.amount").value(100.00))
                    .andExpect(jsonPath("$.type").value("DEPOSIT"));
        }
    }

    @Nested
    @DisplayName("POST /accounts/{id}/withdraw")
    class Withdraw {

        @Test
        @DisplayName("Deve retornar 201 Created com TransactionResponse ao sacar com sucesso")
        void shouldReturn201WithTransactionResponse() throws Exception {
            UUID accountId = UUID.randomUUID();
            UUID transactionId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("100.00");
            BigDecimal balanceAfter = new BigDecimal("400.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transaction transaction = Transaction.builder()
                    .id(transactionId)
                    .accountId(accountId)
                    .type(TransactionType.WITHDRAWAL)
                    .amount(amount)
                    .balanceAfter(balanceAfter)
                    .createdAt(createdAt)
                    .build();

            TransactionResponse response = new TransactionResponse(
                    transactionId, amount, balanceAfter, TransactionType.WITHDRAWAL, createdAt
            );

            WithdrawCommand command = new WithdrawCommand(accountId, amount);
            when(transactionWebMapper.toWithDrawCommand(eq(accountId), any(WithdrawRequest.class))).thenReturn(command);
            when(accountUseCases.withdraw(command)).thenReturn(transaction);
            when(transactionWebMapper.toResponse(transaction)).thenReturn(response);

            mockMvc.perform(post("/accounts/{id}/withdraw", accountId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 100.00}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.transactionId").value(transactionId.toString()))
                    .andExpect(jsonPath("$.amount").value(100.00))
                    .andExpect(jsonPath("$.balanceAfter").value(400.00))
                    .andExpect(jsonPath("$.type").value("WITHDRAWAL"));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found para conta inexistente")
        void shouldReturn404WhenAccountNotFound() throws Exception {
            UUID invalidId = UUID.randomUUID();

            when(transactionWebMapper.toWithDrawCommand(eq(invalidId), any(WithdrawRequest.class))).thenReturn(new WithdrawCommand(invalidId, new BigDecimal("100.00")));
            when(accountUseCases.withdraw(any(WithdrawCommand.class)))
                    .thenThrow(new ResourceNotFoundException("Conta"));

            mockMvc.perform(post("/accounts/{id}/withdraw", invalidId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 100.00}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }

        @Test
        @DisplayName("Deve retornar 422 quando saldo for insuficiente")
        void shouldReturn422WhenInsufficientBalance() throws Exception {
            UUID accountId = UUID.randomUUID();

            when(transactionWebMapper.toWithDrawCommand(eq(accountId), any(WithdrawRequest.class))).thenReturn(new WithdrawCommand(accountId, new BigDecimal("1000.00")));
            when(accountUseCases.withdraw(any(WithdrawCommand.class)))
                    .thenThrow(new BusinessException("Saldo Insuficente para realizar a operação"));

            mockMvc.perform(post("/accounts/{id}/withdraw", accountId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 1000.00}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("Saldo Insuficente para realizar a operação"));
        }

        @Test
        @DisplayName("Deve retornar 422 quando conta estiver bloqueada")
        void shouldReturn422WhenAccountIsBlocked() throws Exception {
            UUID accountId = UUID.randomUUID();

            when(transactionWebMapper.toWithDrawCommand(eq(accountId), any(WithdrawRequest.class))).thenReturn(new WithdrawCommand(accountId, new BigDecimal("50.00")));
            when(accountUseCases.withdraw(any(WithdrawCommand.class)))
                    .thenThrow(new BusinessException("A conta está bloqueada ou inativa."));

            mockMvc.perform(post("/accounts/{id}/withdraw", accountId)
                            .header("X-Idempotency-Key", UUID.randomUUID().toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 50.00}"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("A conta está bloqueada ou inativa."));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando idempotency key já foi processada no saque")
        void shouldReturn409WhenIdempotencyKeyAlreadyProcessedForWithdraw() throws Exception {
            UUID accountId = UUID.randomUUID();
            UUID idempotencyKey = UUID.randomUUID();
            String originalResponse = "{\"transactionId\":\"" + UUID.randomUUID() + "\",\"amount\":50.00,\"balanceAfter\":200.00,\"type\":\"WITHDRAWAL\",\"createdAt\":\"2024-01-01T10:00:00Z\"}";

            when(transactionWebMapper.toWithDrawCommand(eq(accountId), any(WithdrawRequest.class))).thenReturn(new WithdrawCommand(accountId, new BigDecimal("50.00")));
            doThrow(new IdempotencyConflictException(new com.fasterxml.jackson.databind.ObjectMapper().readTree(originalResponse)))
                    .when(idempotencyService).checkAndLock(idempotencyKey, TransactionType.WITHDRAWAL);

            mockMvc.perform(post("/accounts/{id}/withdraw", accountId)
                            .header("X-Idempotency-Key", idempotencyKey.toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 50.00}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.transactionId").exists())
                    .andExpect(jsonPath("$.amount").value(50.00))
                    .andExpect(jsonPath("$.type").value("WITHDRAWAL"));
        }
    }
}

