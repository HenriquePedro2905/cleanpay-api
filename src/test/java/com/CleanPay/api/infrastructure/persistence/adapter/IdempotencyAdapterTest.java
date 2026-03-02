package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.infrastructure.persistence.entity.IdempotencyJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.IdempotencyPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataIdempotencyRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IdempotencyAdapterTest {

    @Mock
    private SpringDataIdempotencyRepository springDataRepository;

    @Mock
    private IdempotencyPersistenceMapper mapper;

    @InjectMocks
    private IdempotencyAdapter adapter;

    @Test
    @DisplayName("findByKey — Deve retornar Optional<IdempotencyRecord> mapeado quando encontrado")
    void shouldFindIdempotencyRecordByKey() {
        UUID key = UUID.randomUUID();
        UUID id = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        IdempotencyJpaEntity jpa = IdempotencyJpaEntity.builder()
                .id(id)
                .key(key)
                .transactionType(TransactionType.DEPOSIT)
                .resourceId(resourceId)
                .responseStatus(201)
                .build();
        IdempotencyRecord record = new IdempotencyRecord(id, key, TransactionType.DEPOSIT, resourceId, null, 201);

        when(springDataRepository.findByKey(key)).thenReturn(Optional.of(jpa));
        when(mapper.toRecord(jpa)).thenReturn(record);

        Optional<IdempotencyRecord> result = adapter.findByKey(key);

        assertTrue(result.isPresent());
        assertEquals(key, result.get().key());
        assertEquals(TransactionType.DEPOSIT, result.get().transactionType());
        verify(springDataRepository).findByKey(key);
        verify(mapper).toRecord(jpa);
    }

    @Test
    @DisplayName("findByKey — Deve retornar Optional.empty() quando não encontrado")
    void shouldReturnEmptyOptionalWhenKeyNotFound() {
        UUID key = UUID.randomUUID();

        when(springDataRepository.findByKey(key)).thenReturn(Optional.empty());

        Optional<IdempotencyRecord> result = adapter.findByKey(key);

        assertTrue(result.isEmpty());
        verify(mapper, never()).toRecord(any(IdempotencyJpaEntity.class));
    }

    @Test
    @DisplayName("save — Deve mapear para JPA e salvar via repository")
    void shouldSaveIdempotencyRecord() {
        UUID id = UUID.randomUUID();
        UUID key = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        IdempotencyRecord record = new IdempotencyRecord(id, key, TransactionType.DEPOSIT, resourceId, null, 201);
        IdempotencyJpaEntity jpa = IdempotencyJpaEntity.builder()
                .id(id)
                .key(key)
                .transactionType(TransactionType.DEPOSIT)
                .resourceId(resourceId)
                .responseStatus(201)
                .build();

        when(mapper.toJpa(record)).thenReturn(jpa);
        when(springDataRepository.save(jpa)).thenReturn(jpa);

        adapter.save(record);

        verify(mapper).toJpa(record);
        verify(springDataRepository).save(jpa);
    }
}
