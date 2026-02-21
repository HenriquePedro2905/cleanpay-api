package com.CleanPay.api.infrastructure.web.controller;

import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.web.dto.AccountResponse;
import com.CleanPay.api.infrastructure.web.dto.BalanceResponse;
import com.CleanPay.api.infrastructure.web.exception.GlobalExceptionHandler;
import com.CleanPay.api.infrastructure.web.mapper.AccountWebMapper;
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
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
}
