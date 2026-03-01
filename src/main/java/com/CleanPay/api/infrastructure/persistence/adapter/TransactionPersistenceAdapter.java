package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.TransactionRepository;
import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.TransactionPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataTransactionRepository;
import com.CleanPay.api.infrastructure.persistence.specification.TransactionSpecifications;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransactionPersistenceAdapter implements TransactionRepository {

    private final SpringDataTransactionRepository springDataRepository;
    private final TransactionPersistenceMapper mapper;

    @Override
    public Transaction save(Transaction transaction) {
        TransactionJpaEntity jpaEntity = mapper.toJpa(transaction);

        TransactionJpaEntity savedEntity = springDataRepository.save(jpaEntity);

        return mapper.toDomain(savedEntity);
    }

    @Override
    public Page<Transaction> findByFilters(UUID id, OffsetDateTime startDate, OffsetDateTime endDate, Pageable pageable) {

        Specification<TransactionJpaEntity> spec = TransactionSpecifications.byFilter(id, startDate, endDate, pageable);

        return springDataRepository.findAll(spec, pageable).map(mapper::toDomain);
    }

    @Override
    public Optional<Transaction> findById(UUID id) {
        return springDataRepository.findById(id).map(mapper::toDomain);
    }

    public List<Transaction> saveAll(List<Transaction> transactions) {

        List<TransactionJpaEntity> entities = transactions.stream().map(mapper::toJpa).toList();

        List<TransactionJpaEntity> saved = springDataRepository.saveAll(entities);

        return saved.stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Transaction> findByTransferId(UUID id) {
        return springDataRepository.findByTransferId(id).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsByReversedTransactionId(UUID transactionId) {
        return springDataRepository.existsByReversedTransactionId(transactionId);
    }
}
