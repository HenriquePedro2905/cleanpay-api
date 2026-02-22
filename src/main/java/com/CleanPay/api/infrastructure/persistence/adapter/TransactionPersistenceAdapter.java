package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.TransactionRepository;
import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.TransactionPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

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
}
