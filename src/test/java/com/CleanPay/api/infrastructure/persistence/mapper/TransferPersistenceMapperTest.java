package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.persistence.entity.TransferJpaEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransferPersistenceMapperTest {

    private final TransferPersistenceMapper mapper = new TransferPersistenceMapper();

    @Nested
    @DisplayName("toDomain — TransferJpaEntity para Transfer")
    class ToDomain {

        @Test
        @DisplayName("Deve mapear todos os campos da JpaEntity para o domínio corretamente")
        void shouldMapAllFieldsFromJpaEntityToDomain() {
            UUID id = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("200.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            TransferJpaEntity entity = TransferJpaEntity.builder()
                    .id(id)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .createdAt(createdAt)
                    .build();

            Transfer result = mapper.toDomain(entity);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(sourceAccountId, result.getSourceAccountId());
            assertEquals(targetAccountId, result.getTargetAccountId());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(TransferStatus.COMPLETED, result.getStatus());
            assertEquals(createdAt, result.getCreatedAt());
        }

        @Test
        @DisplayName("Deve retornar null quando JpaEntity for null")
        void shouldReturnNullWhenJpaEntityIsNull() {
            Transfer result = mapper.toDomain(null);

            assertNull(result);
        }

        @Test
        @DisplayName("Deve mapear JpaEntity com status REVERSED para o domínio corretamente")
        void shouldMapReversedTransferJpaEntityToDomain() {
            UUID id = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("150.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            TransferJpaEntity entity = TransferJpaEntity.builder()
                    .id(id)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.REVERSED)
                    .createdAt(createdAt)
                    .build();

            Transfer result = mapper.toDomain(entity);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(sourceAccountId, result.getSourceAccountId());
            assertEquals(targetAccountId, result.getTargetAccountId());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(TransferStatus.REVERSED, result.getStatus());
            assertEquals(createdAt, result.getCreatedAt());
        }
    }

    @Nested
    @DisplayName("toJpa — Transfer para TransferJpaEntity")
    class ToJpa {

        @Test
        @DisplayName("Deve mapear todos os campos do domínio para a JpaEntity corretamente")
        void shouldMapAllFieldsFromDomainToJpaEntity() {
            UUID id = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("350.75");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transfer transfer = Transfer.builder()
                    .id(id)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.COMPLETED)
                    .createdAt(createdAt)
                    .build();

            TransferJpaEntity result = mapper.toJpa(transfer);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(sourceAccountId, result.getSourceAccountId());
            assertEquals(targetAccountId, result.getTargetAccountId());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(TransferStatus.COMPLETED, result.getStatus());
            assertEquals(createdAt, result.getCreatedAt());
        }

        @Test
        @DisplayName("Deve retornar null quando Transfer for null")
        void shouldReturnNullWhenTransferIsNull() {
            TransferJpaEntity result = mapper.toJpa(null);

            assertNull(result);
        }

        @Test
        @DisplayName("Deve mapear Transfer com status REVERSED para JpaEntity corretamente")
        void shouldMapReversedTransferToJpaEntity() {
            UUID id = UUID.randomUUID();
            UUID sourceAccountId = UUID.randomUUID();
            UUID targetAccountId = UUID.randomUUID();
            BigDecimal amount = new BigDecimal("250.00");
            OffsetDateTime createdAt = OffsetDateTime.now();

            Transfer transfer = Transfer.builder()
                    .id(id)
                    .sourceAccountId(sourceAccountId)
                    .targetAccountId(targetAccountId)
                    .amount(amount)
                    .status(TransferStatus.REVERSED)
                    .createdAt(createdAt)
                    .build();

            TransferJpaEntity result = mapper.toJpa(transfer);

            assertNotNull(result);
            assertEquals(id, result.getId());
            assertEquals(sourceAccountId, result.getSourceAccountId());
            assertEquals(targetAccountId, result.getTargetAccountId());
            assertEquals(0, amount.compareTo(result.getAmount()));
            assertEquals(TransferStatus.REVERSED, result.getStatus());
            assertEquals(createdAt, result.getCreatedAt());
        }
    }
}
