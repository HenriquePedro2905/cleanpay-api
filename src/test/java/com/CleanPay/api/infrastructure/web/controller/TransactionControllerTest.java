package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.usecase.TransactionsUseCases;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.infrastructure.web.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
@Import(GlobalExceptionHandler.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionsUseCases transactionsUseCases;

    @Nested
    @DisplayName("POST /transaction/{id}/reversal")
    class ReverseTransaction {

        @Test
        @DisplayName("Deve retornar 204 No Content quando o estorno for realizado com sucesso")
        void shouldReturn204WhenReversalSucceeds() throws Exception {
            UUID transactionId = UUID.randomUUID();

            doNothing().when(transactionsUseCases).reverse(transactionId);

            mockMvc.perform(post("/transaction/{id}/reversal", transactionId))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("Deve retornar 404 Not Found quando a transação não existir")
        void shouldReturn404WhenTransactionNotFound() throws Exception {
            UUID transactionId = UUID.randomUUID();

            doThrow(new ResourceNotFoundException("Transação"))
                    .when(transactionsUseCases).reverse(transactionId);

            mockMvc.perform(post("/transaction/{id}/reversal", transactionId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value("RECURSO_NAO_ENCONTRADO"))
                    .andExpect(jsonPath("$.message").value("Transação Não encontrada"));
        }

        @Test
        @DisplayName("Deve retornar 422 Unprocessable Entity quando regra de negócio for violada")
        void shouldReturn422WhenBusinessRuleViolation() throws Exception {
            UUID transactionId = UUID.randomUUID();

            doThrow(new BusinessException("Transação já estornada"))
                    .when(transactionsUseCases).reverse(transactionId);

            mockMvc.perform(post("/transaction/{id}/reversal", transactionId))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.type").value("REGRA_NEGOCIO"))
                    .andExpect(jsonPath("$.message").value("Transação já estornada"));
        }
    }
}
