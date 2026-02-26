package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.exception.IdempotencyConflictException;
import com.CleanPay.api.application.service.IdempotencyService;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.application.usecase.TransferUseCases;
import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.web.dto.TransferResponse;
import com.CleanPay.api.infrastructure.web.exception.GlobalExceptionHandler;
import com.CleanPay.api.infrastructure.web.mapper.TransferWebMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransferController.class)
@Import(GlobalExceptionHandler.class)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferUseCases transferUseCases;

    @MockitoBean
    private IdempotencyService idempotencyService;

    @MockitoBean
    private TransferWebMapper transferWebMapper;

    @Nested
    @DisplayName("POST /transfer")
    class CreateTransfer {

        @Test
        @DisplayName("Deve retornar 200 OK com TransferResponse ao transferir com sucesso")
        void shouldReturn200WithTransferResponse() throws Exception {
            UUID transferId = UUID.randomUUID();
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("150.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transfer transfer = Transfer.builder()
                    .id(transferId)
                    .sourceAccountId(sourceId)
                    .targetAccountId(targetId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .createdAt(createdAt)
                    .build();

            TransferResponse response = new TransferResponse(
                    transferId, sourceId, targetId, amount, TransferStatus.COMPLETED, createdAt
            );

            when(transferWebMapper.toCommand(any())).thenReturn(
                    new com.CleanPay.api.application.usecase.dto.TransferCommand(sourceId, targetId, amount));
            when(transferUseCases.create(any())).thenReturn(transfer);
            when(transferWebMapper.toResponse(transfer)).thenReturn(response);

            String requestBody = String.format(
                    "{\"sourceAccountId\": \"%s\", \"targetAccountId\": \"%s\", \"amount\": 150.00}",
                    sourceId, targetId
            );

            mockMvc.perform(post("/transfer")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(transferId.toString()))
                    .andExpect(jsonPath("$.sourceAccountId").value(sourceId.toString()))
                    .andExpect(jsonPath("$.targetAccountId").value(targetId.toString()))
                    .andExpect(jsonPath("$.amount").value(150.00))
                    .andExpect(jsonPath("$.status").value("COMPLETED"));
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando conta de origem ou destino não existir")
        void shouldReturn404WhenAccountNotFound() throws Exception {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            when(transferWebMapper.toCommand(any())).thenReturn(
                    new com.CleanPay.api.application.usecase.dto.TransferCommand(sourceId, targetId, new BigDecimal("100.00")));
            when(transferUseCases.create(any()))
                    .thenThrow(new ResourceNotFoundException("Conta"));

            String requestBody = String.format(
                    "{\"sourceAccountId\": \"%s\", \"targetAccountId\": \"%s\", \"amount\": 100.00}",
                    sourceId, targetId
            );

            mockMvc.perform(post("/transfer")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Conta Não encontrada"));
        }

        @Test
        @DisplayName("Deve retornar 422 quando saldo for insuficiente")
        void shouldReturn422WhenInsufficientBalance() throws Exception {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            when(transferWebMapper.toCommand(any())).thenReturn(
                    new com.CleanPay.api.application.usecase.dto.TransferCommand(sourceId, targetId, new BigDecimal("1000.00")));
            when(transferUseCases.create(any()))
                    .thenThrow(new BusinessException("Saldo Insuficente para realizar a operação"));

            String requestBody = String.format(
                    "{\"sourceAccountId\": \"%s\", \"targetAccountId\": \"%s\", \"amount\": 1000.00}",
                    sourceId, targetId
            );

            mockMvc.perform(post("/transfer")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("Saldo Insuficente para realizar a operação"));
        }

        @Test
        @DisplayName("Deve retornar 422 quando conta estiver bloqueada")
        void shouldReturn422WhenAccountIsBlocked() throws Exception {
            UUID sourceId = UUID.randomUUID();
            UUID targetId = UUID.randomUUID();

            when(transferWebMapper.toCommand(any())).thenReturn(
                    new com.CleanPay.api.application.usecase.dto.TransferCommand(sourceId, targetId, new BigDecimal("100.00")));
            when(transferUseCases.create(any()))
                    .thenThrow(new BusinessException("A conta está bloqueada ou inativa."));

            String requestBody = String.format(
                    "{\"sourceAccountId\": \"%s\", \"targetAccountId\": \"%s\", \"amount\": 100.00}",
                    sourceId, targetId
            );

            mockMvc.perform(post("/transfer")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("A conta está bloqueada ou inativa."));
        }

        @Test
        @DisplayName("Deve retornar 422 quando origem e destino forem a mesma conta")
        void shouldReturn422WhenSourceEqualsTarget() throws Exception {
            UUID sameId = UUID.randomUUID();

            when(transferWebMapper.toCommand(any())).thenReturn(
                    new com.CleanPay.api.application.usecase.dto.TransferCommand(sameId, sameId, new BigDecimal("100.00")));
            when(transferUseCases.create(any()))
                    .thenThrow(new BusinessException("Não é permitido transferir para a mesma conta."));

            String requestBody = String.format(
                    "{\"sourceAccountId\": \"%s\", \"targetAccountId\": \"%s\", \"amount\": 100.00}",
                    sameId, sameId
            );

            mockMvc.perform(post("/transfer")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("Não é permitido transferir para a mesma conta."));
        }

        @Test
        @DisplayName("Deve retornar 409 Conflict quando idempotency key já foi processada na transferência")
        void shouldReturn409WhenIdempotencyKeyAlreadyProcessedForTransfer() throws Exception {
            UUID sameId = UUID.randomUUID();
            UUID idempotencyKey = UUID.randomUUID();
            String originalResponse = "{\"id\":\"" + UUID.randomUUID() + "\",\"sourceAccountId\":\"" + sameId + "\",\"targetAccountId\":\"" + sameId + "\",\"amount\":100.00,\"status\":\"COMPLETED\",\"createdAt\":\"2024-01-01T10:00:00Z\"}";

            when(transferWebMapper.toCommand(any())).thenReturn(
                    new com.CleanPay.api.application.usecase.dto.TransferCommand(sameId, sameId, new BigDecimal("100.00")));
            doThrow(new IdempotencyConflictException(new com.fasterxml.jackson.databind.ObjectMapper().readTree(originalResponse)))
                    .when(idempotencyService).checkAndLock(idempotencyKey, TransactionType.DEPOSIT);

            String requestBody = String.format(
                    "{\"sourceAccountId\": \"%s\", \"targetAccountId\": \"%s\", \"amount\": 100.00}",
                    sameId, sameId
            );

            mockMvc.perform(post("/transfer")
                            .header("X-Idempotency-Key", idempotencyKey.toString())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.amount").value(100.00))
                    .andExpect(jsonPath("$.status").value("COMPLETED"));
        }
    }
}
