package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.TransactionPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataTransactionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionPersistenceAdapterTest {

    @Mock
    private SpringDataTransactionRepository springDataRepository;

    @Mock
    private TransactionPersistenceMapper mapper;

    @InjectMocks
    private TransactionPersistenceAdapter adapter;

    private Transaction buildDomainTransaction(UUID id, UUID accountId) {
        return Transaction.builder()
                .id(id)
                .accountId(accountId)
                .type(TransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .balanceAfter(new BigDecimal("500.00"))
                .description("Depósito")
                .createdAt(OffsetDateTime.now())
                .build();
    }

    private TransactionJpaEntity buildJpaEntity(UUID id, UUID accountId) {
        return TransactionJpaEntity.builder()
                .id(id)
                .accountId(accountId)
                .type(TransactionType.DEPOSIT)
                .amount(new BigDecimal("100.00"))
                .balanceAfter(new BigDecimal("500.00"))
                .description("Depósito")
                .createdAt(OffsetDateTime.now())
                .build();
    }

    @Test
    @DisplayName("save — Deve mapear para JPA, salvar e retornar domínio mapeado")
    void shouldSaveTransactionAndReturnMappedDomain() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Transaction domain = buildDomainTransaction(id, accountId);
        TransactionJpaEntity jpa = buildJpaEntity(id, accountId);

        when(mapper.toJpa(domain)).thenReturn(jpa);
        when(springDataRepository.save(jpa)).thenReturn(jpa);
        when(mapper.toDomain(jpa)).thenReturn(domain);

        Transaction result = adapter.save(domain);

        assertNotNull(result);
        assertEquals(id, result.getId());
        verify(mapper).toJpa(domain);
        verify(springDataRepository).save(jpa);
        verify(mapper).toDomain(jpa);
    }

    @Test
    @DisplayName("findByFilters — Deve construir Specification e delegar ao repository paginado")
    @SuppressWarnings("unchecked")
    void shouldFindByFiltersUsingSpecification() {
        UUID accountId = UUID.randomUUID();
        UUID transactionId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 25);
        OffsetDateTime startDate = OffsetDateTime.now().minusDays(7);
        OffsetDateTime endDate = OffsetDateTime.now();

        TransactionJpaEntity jpa = buildJpaEntity(transactionId, accountId);
        Transaction domain = buildDomainTransaction(transactionId, accountId);
        Page<TransactionJpaEntity> jpaPage = new PageImpl<>(List.of(jpa));

        when(springDataRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(jpaPage);
        when(mapper.toDomain(jpa)).thenReturn(domain);

        Page<Transaction> result = adapter.findByFilters(accountId, startDate, endDate, pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(domain, result.getContent().get(0));
        verify(springDataRepository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    @DisplayName("findById — Deve retornar Optional<Transaction> mapeado quando encontrado")
    void shouldReturnTransactionByIdWhenExists() {
        UUID id = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        TransactionJpaEntity jpa = buildJpaEntity(id, accountId);
        Transaction domain = buildDomainTransaction(id, accountId);

        when(springDataRepository.findById(id)).thenReturn(Optional.of(jpa));
        when(mapper.toDomain(jpa)).thenReturn(domain);

        Optional<Transaction> result = adapter.findById(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().getId());
    }

    @Test
    @DisplayName("findById — Deve retornar Optional.empty() quando não encontrado")
    void shouldReturnEmptyOptionalWhenTransactionNotFound() {
        UUID id = UUID.randomUUID();

        when(springDataRepository.findById(id)).thenReturn(Optional.empty());

        Optional<Transaction> result = adapter.findById(id);

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("findByTransferId — Deve retornar lista de transações de domínio mapeadas")
    void shouldReturnListOfTransactionsByTransferId() {
        UUID transferId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        TransactionJpaEntity jpa = buildJpaEntity(txId, accountId);
        Transaction domain = buildDomainTransaction(txId, accountId);

        when(springDataRepository.findByTransferId(transferId)).thenReturn(List.of(jpa));
        when(mapper.toDomain(jpa)).thenReturn(domain);

        List<Transaction> result = adapter.findByTransferId(transferId);

        assertEquals(1, result.size());
        assertEquals(txId, result.get(0).getId());
        verify(springDataRepository).findByTransferId(transferId);
    }

    @Test
    @DisplayName("existsByReversedTransactionId — Deve retornar true quando estorno existe")
    void shouldReturnTrueWhenReversedTransactionExists() {
        UUID transactionId = UUID.randomUUID();

        when(springDataRepository.existsByReversedTransactionId(transactionId)).thenReturn(true);

        assertTrue(adapter.existsByReversedTransactionId(transactionId));
        verify(springDataRepository).existsByReversedTransactionId(transactionId);
    }

    @Test
    @DisplayName("existsByReversedTransactionId — Deve retornar false quando estorno não existe")
    void shouldReturnFalseWhenReversedTransactionDoesNotExist() {
        UUID transactionId = UUID.randomUUID();

        when(springDataRepository.existsByReversedTransactionId(transactionId)).thenReturn(false);

        assertFalse(adapter.existsByReversedTransactionId(transactionId));
    }
}
