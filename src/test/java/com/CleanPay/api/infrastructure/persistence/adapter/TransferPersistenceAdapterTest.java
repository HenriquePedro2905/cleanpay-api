package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.persistence.entity.TransferJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.TransferPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataTransferRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferPersistenceAdapterTest {

    @Mock
    private SpringDataTransferRepository springDataRepository;

    @Mock
    private TransferPersistenceMapper mapper;

    @InjectMocks
    private TransferPersistenceAdapter adapter;

    private Transfer buildDomainTransfer(UUID id) {
        return Transfer.builder()
                .id(id)
                .sourceAccountId(UUID.randomUUID())
                .targetAccountId(UUID.randomUUID())
                .amount(new BigDecimal("200.00"))
                .status(TransferStatus.COMPLETED)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    private TransferJpaEntity buildJpaEntity(UUID id) {
        return TransferJpaEntity.builder()
                .id(id)
                .sourceAccountId(UUID.randomUUID())
                .targetAccountId(UUID.randomUUID())
                .amount(new BigDecimal("200.00"))
                .status(TransferStatus.COMPLETED)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    @Test
    @DisplayName("save — Deve mapear para JPA, salvar e retornar domínio mapeado")
    void shouldSaveTransferAndReturnMappedDomain() {
        UUID id = UUID.randomUUID();
        Transfer domain = buildDomainTransfer(id);
        TransferJpaEntity jpa = buildJpaEntity(id);

        when(mapper.toJpa(domain)).thenReturn(jpa);
        when(springDataRepository.save(jpa)).thenReturn(jpa);
        when(mapper.toDomain(jpa)).thenReturn(domain);

        Transfer result = adapter.save(domain);

        assertNotNull(result);
        assertEquals(id, result.getId());
        verify(mapper).toJpa(domain);
        verify(springDataRepository).save(jpa);
        verify(mapper).toDomain(jpa);
    }

    @Test
    @DisplayName("findById — Deve retornar Optional<Transfer> mapeado quando encontrado")
    void shouldFindTransferByIdAndReturnMappedOptional() {
        UUID id = UUID.randomUUID();
        TransferJpaEntity jpa = buildJpaEntity(id);
        Transfer domain = buildDomainTransfer(id);

        when(springDataRepository.findById(id)).thenReturn(Optional.of(jpa));
        when(mapper.toDomain(jpa)).thenReturn(domain);

        Optional<Transfer> result = adapter.findById(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().getId());
        verify(springDataRepository).findById(id);
    }

    @Test
    @DisplayName("findById — Deve retornar Optional.empty() quando transferência não existir")
    void shouldReturnEmptyOptionalWhenTransferNotFound() {
        UUID id = UUID.randomUUID();

        when(springDataRepository.findById(id)).thenReturn(Optional.empty());

        Optional<Transfer> result = adapter.findById(id);

        assertTrue(result.isEmpty());
        verify(mapper, never()).toDomain(any(TransferJpaEntity.class));
    }
}
