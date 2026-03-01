package com.CleanPay.api.infrastructure.persistence.repository;

import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SpringDataTransactionRepository extends
        JpaRepository<TransactionJpaEntity, UUID>,
        JpaSpecificationExecutor<TransactionJpaEntity> {
        List<TransactionJpaEntity> findByTransferId(UUID id);
        boolean existsByReversedTransactionId(UUID reversedTransactionId);
}
