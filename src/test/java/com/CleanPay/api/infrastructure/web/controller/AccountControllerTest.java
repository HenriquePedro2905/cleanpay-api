package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.exception.IdempotencyConflictException;
import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.application.usecase.TransactionsUseCases;
import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.enums.AccountStatus;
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
import java.time.LocalDate;
import java.util.UUID;
import java.util.List;
import java.util.Collections;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
    private TransactionsUseCases transactionsUseCases;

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
                    .status(AccountStatus.ACTIVE)
                    .build();

            AccountResponse response = new AccountResponse(generatedId, holderName, BigDecimal.ZERO, AccountStatus.ACTIVE);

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
                    transactionId, amount, balanceAfter, TransactionType.DEPOSIT, "Deposited", createdAt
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
                    transactionId, amount, balanceAfter, TransactionType.WITHDRAWAL, "Withdrawn", createdAt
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

    @Nested
    @DisplayName("GET /accounts/{id}/statements")
    class GetStatements {

        @Test
        @DisplayName("Deve retornar 200 OK com extrato paginado para conta existente (Scenario 1)")
        void shouldReturn200AndPaginatedStatementsWhenAccountExists() throws Exception {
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

            TransactionResponse responseItem = new TransactionResponse(
                    transactionId, amount, balanceAfter, TransactionType.DEPOSIT, "Deposited", createdAt
            );

            Page<Transaction> pageResponse = new PageImpl<>(
                    List.of(transaction)
            );

            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 25)
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), any(), any(), eq(0), eq(25))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenReturn(pageResponse);
            when(transactionWebMapper.toResponse(transaction)).thenReturn(responseItem);

            mockMvc.perform(get("/accounts/{id}/statements", accountId)
                            .param("page", "0")
                            .param("size", "25"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].transactionId").value(transactionId.toString()))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.totalPages").value(1))
                    .andExpect(jsonPath("$.totalItems").value(1));
        }

        @Test
        @DisplayName("Deve retornar 200 OK com statements filtrados por data (Scenario 2)")
        void shouldReturn200AndStatementsFilteredByDate() throws Exception {
            UUID accountId = UUID.randomUUID();
            String startDateStr = "2023-01-01";
            String endDateStr = "2023-12-31";

            Page<Transaction> pageResponse = new PageImpl<>(Collections.emptyList());
            StatementCommand command = new StatementCommand(
                    accountId, OffsetDateTime.parse("2023-01-01T00:00:00Z"), OffsetDateTime.parse("2023-12-31T23:59:59.999999999Z"), PageRequest.of(0, 25)
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), eq(LocalDate.parse(startDateStr)), eq(LocalDate.parse(endDateStr)), eq(0), eq(25))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenReturn(pageResponse);

            mockMvc.perform(get("/accounts/{id}/statements", accountId)
                            .param("startDate", startDateStr)
                            .param("endDate", endDateStr))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }

        @Test
        @DisplayName("Deve retornar 200 OK com metadados corretos de paginacao (Scenario 3 e 4)")
        void shouldReturn200WithCorrectPaginationMetadata() throws Exception {
            UUID accountId = UUID.randomUUID();
            Page<Transaction> pageResponse = new PageImpl<>(Collections.emptyList(), PageRequest.of(1, 5), 12);
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(1, 5)
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), any(), any(), eq(1), eq(5))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenReturn(pageResponse);

            mockMvc.perform(get("/accounts/{id}/statements", accountId)
                            .param("page", "1")
                            .param("size", "5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andExpect(jsonPath("$.totalItems").value(12));
        }

        @Test
        @DisplayName("Deve retornar 200 OK e lista vazia para conta sem transacoes (Scenario 5)")
        void shouldReturn200AndEmptyListWhenAccountHasNoTransactions() throws Exception {
            UUID accountId = UUID.randomUUID();
            Page<Transaction> pageResponse = new PageImpl<>(Collections.emptyList());
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 25)
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), any(), any(), eq(0), eq(25))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenReturn(pageResponse);

            mockMvc.perform(get("/accounts/{id}/statements", accountId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty())
                    .andExpect(jsonPath("$.totalItems").value(0))
                    .andExpect(jsonPath("$.totalPages").value(1));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found para conta inexistente (Error Scenario 1)")
        void shouldReturn404WhenAccountDoesNotExist() throws Exception {
            UUID invalidId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    invalidId, null, null, PageRequest.of(0, 25)
            );

            when(transactionWebMapper.toStatementCommand(eq(invalidId), any(), any(), eq(0), eq(25))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenThrow(new ResourceNotFoundException("Conta"));

            mockMvc.perform(get("/accounts/{id}/statements", invalidId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }

        @Test
        @DisplayName("Deve retornar 422 Unprocessable Entity quando startDate é posterior a endDate (Error Scenario 2)")
        void shouldReturn422WhenStartDateIsAfterEndDate() throws Exception {
            UUID accountId = UUID.randomUUID();
            String startDateStr = "2023-12-31";
            String endDateStr = "2023-01-01";

            StatementCommand command = new StatementCommand(
                    accountId, OffsetDateTime.parse("2023-12-31T00:00:00Z"), OffsetDateTime.parse("2023-01-01T23:59:59.999999999Z"), PageRequest.of(0, 25)
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), eq(LocalDate.parse(startDateStr)), eq(LocalDate.parse(endDateStr)), eq(0), eq(25))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenThrow(new BusinessException("A data de início não pode ser posterior à data de fim."));

            mockMvc.perform(get("/accounts/{id}/statements", accountId)
                            .param("startDate", startDateStr)
                            .param("endDate", endDateStr))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("A data de início não pode ser posterior à data de fim."));
        }

        @Test
        @DisplayName("Deve retornar 422 Unprocessable Entity quando page é negativo (Error Scenario 3)")
        void shouldReturn422WhenPageIsNegative() throws Exception {
            UUID accountId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 25) // mock is simplified here
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), any(), any(), eq(-1), eq(25))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenThrow(new BusinessException("O número da página não pode ser negativo."));

            mockMvc.perform(get("/accounts/{id}/statements", accountId)
                            .param("page", "-1"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("O número da página não pode ser negativo."));
        }

        @Test
        @DisplayName("Deve retornar 422 Unprocessable Entity quando size é zero ou negativo (Error Scenario 4)")
        void shouldReturn422WhenSizeIsZeroOrNegative() throws Exception {
            UUID accountId = UUID.randomUUID();
            StatementCommand command = new StatementCommand(
                    accountId, null, null, PageRequest.of(0, 1) // mock is simplified here
            );

            when(transactionWebMapper.toStatementCommand(eq(accountId), any(), any(), eq(0), eq(0))).thenReturn(command);
            when(transactionsUseCases.getStatement(command)).thenThrow(new BusinessException("O tamanho da página deve ser maior que zero."));

            mockMvc.perform(get("/accounts/{id}/statements", accountId)
                            .param("size", "0"))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("O tamanho da página deve ser maior que zero."));
        }
    }

    @Nested
    @DisplayName("PATCH /accounts/{id}/block")
    class BlockAccount {

        @Test
        @DisplayName("Deve retornar 204 No Content ao bloquear conta existente")
        void shouldReturn204WhenBlockingExistingAccount() throws Exception {
            UUID accountId = UUID.randomUUID();

            doNothing().when(accountUseCases).blockAccount(accountId);

            mockMvc.perform(patch("/accounts/{id}/block", accountId))
                    .andExpect(status().isNoContent());

            verify(accountUseCases).blockAccount(accountId);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found ao bloquear conta inexistente")
        void shouldReturn404WhenBlockingNonExistentAccount() throws Exception {
            UUID invalidId = UUID.randomUUID();

            doThrow(new ResourceNotFoundException("Conta"))
                    .when(accountUseCases).blockAccount(invalidId);

            mockMvc.perform(patch("/accounts/{id}/block", invalidId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }
    }

    @Nested
    @DisplayName("PATCH /accounts/{id}/activate")
    class ActivateAccount {

        @Test
        @DisplayName("Deve retornar 204 No Content ao ativar conta bloqueada")
        void shouldReturn204WhenActivatingBlockedAccount() throws Exception {
            UUID accountId = UUID.randomUUID();

            doNothing().when(accountUseCases).activateAccount(accountId);

            mockMvc.perform(patch("/accounts/{id}/activate", accountId))
                    .andExpect(status().isNoContent());

            verify(accountUseCases).activateAccount(accountId);
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found ao ativar conta inexistente")
        void shouldReturn404WhenActivatingNonExistentAccount() throws Exception {
            UUID invalidId = UUID.randomUUID();

            doThrow(new ResourceNotFoundException("Conta"))
                    .when(accountUseCases).activateAccount(invalidId);

            mockMvc.perform(patch("/accounts/{id}/activate", invalidId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }
    }

    @Nested
    @DisplayName("GlobalExceptionHandler — IdempotencyConflict com body null")
    class IdempotencyNullBody {

        @Test
        @DisplayName("Deve retornar 409 Conflict com body vazio quando responseBody da IdempotencyConflictException é null")
        void shouldReturn409WithNullBodyWhenResponseBodyIsNull() throws Exception {
            UUID accountId = UUID.randomUUID();
            UUID idempotencyKey = UUID.randomUUID();

            doThrow(new IdempotencyConflictException(null))
                    .when(idempotencyService).checkAndLock(idempotencyKey, TransactionType.DEPOSIT);

            mockMvc.perform(post("/accounts/{id}/deposit", accountId)
                            .header("X-Idempotency-Key", idempotencyKey.toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\": 100.00}"))
                    .andExpect(status().isConflict())
                    .andExpect(content().string(""));
        }
    }
}
