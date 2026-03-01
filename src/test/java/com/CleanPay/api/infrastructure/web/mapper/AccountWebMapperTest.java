package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.web.dto.AccountRequest;
import com.CleanPay.api.infrastructure.web.dto.AccountResponse;
import com.CleanPay.api.infrastructure.web.dto.BalanceResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AccountWebMapperTest {

    private final AccountWebMapper mapper = new AccountWebMapper();

    @Nested
    @DisplayName("toDomain — AccountRequest para holderName")
    class ToDomain {

        @Test
        @DisplayName("Deve extrair holderName do AccountRequest corretamente")
        void shouldExtractHolderNameFromRequest() {
            AccountRequest request = new AccountRequest("Pedro Silva");

            String result = mapper.toDomain(request);

            assertEquals("Pedro Silva", result);
        }
    }

    @Nested
    @DisplayName("toResponse — Account para AccountResponse")
    class ToResponse {

        @Test
        @DisplayName("Deve mapear todos os campos do Account para AccountResponse")
        void shouldMapAllFieldsToAccountResponse() {
            UUID id = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("500.00");

            Account account = Account.builder()
                    .id(id)
                    .holder_name("Maria Oliveira")
                    .balance(balance)
                    .status(AccountStatus.ACTIVE)
                    .build();

            AccountResponse result = mapper.toResponse(account);

            assertNotNull(result);
            assertEquals(id, result.id());
            assertEquals("Maria Oliveira", result.holderName());
            assertEquals(0, balance.compareTo(result.balance()));
            assertEquals(AccountStatus.ACTIVE, result.status());
        }
    }

    @Nested
    @DisplayName("toBalanceResponse — ID e balance para BalanceResponse")
    class ToBalanceResponse {

        @Test
        @DisplayName("Deve mapear id e balance para BalanceResponse corretamente")
        void shouldMapIdAndBalanceToBalanceResponse() {
            UUID id = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("1250.75");

            BalanceResponse result = mapper.toBalanceResponse(id, balance);

            assertNotNull(result);
            assertEquals(id, result.id());
            assertEquals(0, balance.compareTo(result.balance()));
        }
    }
}
