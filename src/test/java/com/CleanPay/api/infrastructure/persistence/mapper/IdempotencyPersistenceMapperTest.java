package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.infrastructure.persistence.entity.IdempotencyJpaEntity;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IdempotencyPersistenceMapperTest {

    private IdempotencyPersistenceMapper mapper;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mapper = new IdempotencyPersistenceMapper();
        objectMapper = new ObjectMapper();
    }


    @Nested
    @DisplayName("toRecord — JpaEntity para Record")
    class ToRecord {

        @Test
        @DisplayName("Deve mapear IdempotencyJpaEntity para IdempotencyRecord")
        void shouldMapJpaEntityToRecord() {
            // Arrange
            UUID id = UUID.randomUUID();
            UUID key = UUID.randomUUID();
            UUID resourceId = UUID.randomUUID();
            var responseBody = objectMapper.createObjectNode().put("message", "Success");

            IdempotencyJpaEntity jpaEntity = IdempotencyJpaEntity.builder()
                    .id(id)
                    .key(key)
                    .transactionType(TransactionType.DEPOSIT)
                    .resourceId(resourceId)
                    .responseStatus(200)
                    .responseBody(responseBody)
                    .build();

            // Act
            IdempotencyRecord record = mapper.toRecord(jpaEntity);

            // Assert
            assertThat(record.id()).isEqualTo(id);
            assertThat(record.key()).isEqualTo(key);
            assertThat(record.transactionType()).isEqualTo(TransactionType.DEPOSIT);
            assertThat(record.resourceId()).isEqualTo(resourceId);
            assertThat(record.responseStatus()).isEqualTo(200);
            assertThat(record.responseBody()).isEqualTo(responseBody);
        }
    }

    @Nested
    @DisplayName("toJpa — Record para JpaEntity")
    class ToJpa {

        @Test
        @DisplayName("Deve mapear IdempotencyRecord para IdempotencyJpaEntity")
        void shouldMapRecordToJpaEntity() {
            // Arrange
            UUID id = UUID.randomUUID();
            UUID key = UUID.randomUUID();
            UUID resourceId = UUID.randomUUID();
            var responseBody = objectMapper.createObjectNode().put("message", "Success");

            IdempotencyRecord record = new IdempotencyRecord(
                    id,
                    key,
                    TransactionType.WITHDRAWAL,
                    resourceId,
                    responseBody,
                    201
            );

            // Act
            IdempotencyJpaEntity jpaEntity = mapper.toJpa(record);

            // Assert
            assertThat(jpaEntity.getId()).isEqualTo(id);
            assertThat(jpaEntity.getKey()).isEqualTo(key);
            assertThat(jpaEntity.getTransactionType()).isEqualTo(TransactionType.WITHDRAWAL);
            assertThat(jpaEntity.getResourceId()).isEqualTo(resourceId);
            assertThat(jpaEntity.getResponseStatus()).isEqualTo(201);
            assertThat(jpaEntity.getResponseBody()).isEqualTo(responseBody);
        }
    }
}
