package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.persistence.entity.AccountJpaEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AccountPersistenceMapperTest {

    private final AccountPersistenceMapper mapper = new AccountPersistenceMapper();

    @Nested
    @DisplayName("toDomain — JpaEntity para Account")
    class ToDomain {

        @Test
        @DisplayName("Deve mapear todos os campos da JpaEntity para o domínio corretamente")
        void shouldMapAllFieldsFromJpaEntityToDomain() {
            UUID id = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("250.50");

            AccountJpaEntity jpaEntity = AccountJpaEntity.builder()
                    .id(id)
                    .holderName("Pedro Silva")
                    .balance(balance)
                    .status(AccountStatus.ACTIVE)
                    .build();

            Account result = mapper.toDomain(jpaEntity);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals("Pedro Silva", result.getHolder_name());
            assertEquals(0, balance.compareTo(result.getBalance()));
            assertEquals(AccountStatus.ACTIVE, result.getStatus());
        }

        @Test
        @DisplayName("Deve retornar null quando JpaEntity for null")
        void shouldReturnNullWhenJpaEntityIsNull() {
            Account result = mapper.toDomain(null);

            assertNull(result);
        }
    }

    @Nested
    @DisplayName("toJpa — Account para JpaEntity")
    class ToJpa {

        @Test
        @DisplayName("Deve mapear todos os campos do domínio para a JpaEntity corretamente")
        void shouldMapAllFieldsFromDomainToJpaEntity() {
            UUID id = UUID.randomUUID();
            BigDecimal balance = new BigDecimal("100.00");

            Account account = Account.builder()
                    .id(id)
                    .holder_name("Maria Oliveira")
                    .balance(balance)
                    .status(AccountStatus.ACTIVE)
                    .build();

            AccountJpaEntity result = mapper.toJpa(account);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals("Maria Oliveira", result.getHolderName());
            assertEquals(0, balance.compareTo(result.getBalance()));
            assertEquals(AccountStatus.ACTIVE, result.getStatus());
        }

        @Test
        @DisplayName("Deve retornar null quando Account for null")
        void shouldReturnNullWhenAccountIsNull() {
            AccountJpaEntity result = mapper.toJpa(null);

            assertNull(result);
        }
    }
}
