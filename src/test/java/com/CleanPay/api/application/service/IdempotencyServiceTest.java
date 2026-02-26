package com.CleanPay.api.application.service;

import com.CleanPay.api.application.exception.IdempotencyConflictException;
import com.CleanPay.api.application.port.out.IdempotencyPort;
import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;
import com.CleanPay.api.domain.enums.TransactionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    @Mock
    private IdempotencyPort idempotencyPort;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private IdempotencyService idempotencyService;

    @Captor
    private ArgumentCaptor<IdempotencyRecord> recordCaptor;

    private UUID idempotencyKey;

    @BeforeEach
    void setUp() {
        idempotencyKey = UUID.randomUUID();
    }


    @Nested
    @DisplayName("checkAndLock - Verificação e bloqueio de chave")
    class CheckAndLock {

        @Test
        @DisplayName("Deve salvar novo registro e retornar quando chave for inédita")
        void checkAndLock_whenKeyIsNew_shouldSaveAndReturn() {
            // Arrange
            when(idempotencyPort.findByKey(idempotencyKey)).thenReturn(Optional.empty());

            // Act
            idempotencyService.checkAndLock(idempotencyKey, TransactionType.DEPOSIT);

            // Assert
            verify(idempotencyPort).findByKey(idempotencyKey);
            verify(idempotencyPort).save(recordCaptor.capture());

            IdempotencyRecord savedRecord = recordCaptor.getValue();
            assertThat(savedRecord.id()).isNull();
            assertThat(savedRecord.key()).isEqualTo(idempotencyKey);
            assertThat(savedRecord.transactionType()).isEqualTo(TransactionType.DEPOSIT);
            assertThat(savedRecord.resourceId()).isNull();
            assertThat(savedRecord.responseBody()).isNull();
            assertThat(savedRecord.responseStatus()).isNull();
        }

        @Test
        @DisplayName("Deve lançar IdempotencyConflictException quando chave já existir")
        void checkAndLock_whenKeyExists_shouldThrowException() {
            // Arrange
            var existingRecord = new IdempotencyRecord(UUID.randomUUID(), idempotencyKey, TransactionType.DEPOSIT, UUID.randomUUID(), null, 201);
            when(idempotencyPort.findByKey(idempotencyKey)).thenReturn(Optional.of(existingRecord));

            // Act & Assert
            assertThatThrownBy(() -> idempotencyService.checkAndLock(idempotencyKey, TransactionType.DEPOSIT))
                    .isInstanceOf(IdempotencyConflictException.class);
                    
            verify(idempotencyPort).findByKey(idempotencyKey);
            verify(idempotencyPort, never()).save(any());
        }

        @Test
        @DisplayName("Não deve fazer nada quando chave for nula no checkAndLock")
        void checkAndLock_whenKeyIsNull_shouldDoNothing() {
            // Act
            idempotencyService.checkAndLock(null, TransactionType.DEPOSIT);

            // Assert
            verify(idempotencyPort, never()).findByKey(any());
            verify(idempotencyPort, never()).save(any());
        }
    }

    @Nested
    @DisplayName("saveResult - Salvar resultado do processamento")
    class SaveResult {

        @Test
        @DisplayName("Deve atualizar registro existente com detalhes da resposta")
        void saveResult_whenKeyExists_shouldUpdateRecord() {
            // Arrange
            UUID recordId = UUID.randomUUID();
            UUID resourceId = UUID.randomUUID();
            Object responsePayload = "Success";
            int responseStatus = 201;

            var existingRecord = new IdempotencyRecord(recordId, idempotencyKey, TransactionType.DEPOSIT, null, null, null);
            when(idempotencyPort.findByKey(idempotencyKey)).thenReturn(Optional.of(existingRecord));
            
            var jsonNode = new ObjectMapper().createObjectNode().put("status", "Success");
            when(objectMapper.valueToTree(responsePayload)).thenReturn(jsonNode);

            // Act
            idempotencyService.saveResult(idempotencyKey, resourceId, responsePayload, responseStatus);

            // Assert
            verify(idempotencyPort).findByKey(idempotencyKey);
            verify(idempotencyPort).save(recordCaptor.capture());

            IdempotencyRecord updatedRecord = recordCaptor.getValue();
            assertThat(updatedRecord.id()).isEqualTo(recordId);
            assertThat(updatedRecord.key()).isEqualTo(idempotencyKey);
            assertThat(updatedRecord.transactionType()).isEqualTo(TransactionType.DEPOSIT);
            assertThat(updatedRecord.resourceId()).isEqualTo(resourceId);
            assertThat(updatedRecord.responseBody()).isEqualTo(jsonNode);
            assertThat(updatedRecord.responseStatus()).isEqualTo(responseStatus);
        }

        @Test
        @DisplayName("Não deve atualizar quando chave existir mas registro não for encontrado")
        void saveResult_whenKeyExistsButRecordNotFound_shouldNotUpdate() {
            // Arrange
            UUID resourceId = UUID.randomUUID();
            Object responsePayload = "Success";
            
            when(objectMapper.valueToTree(responsePayload)).thenReturn(null);
            when(idempotencyPort.findByKey(idempotencyKey)).thenReturn(Optional.empty());

            // Act
            idempotencyService.saveResult(idempotencyKey, resourceId, responsePayload, 201);

            // Assert
            verify(idempotencyPort).findByKey(idempotencyKey);
            verify(idempotencyPort, never()).save(any());
        }
        
        @Test
        @DisplayName("Não deve fazer nada quando chave for nula no saveResult")
        void saveResult_whenKeyIsNull_shouldDoNothing() {
            // Act
            idempotencyService.saveResult(null, UUID.randomUUID(), "payload", 200);

            // Assert
            verify(idempotencyPort, never()).findByKey(any());
            verify(idempotencyPort, never()).save(any());
            verify(objectMapper, never()).valueToTree(any());
        }
    }
}
