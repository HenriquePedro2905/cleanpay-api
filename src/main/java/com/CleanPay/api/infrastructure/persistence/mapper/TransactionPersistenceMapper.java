package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class TransactionPersistenceMapper {
    public Transaction toDomain(TransactionJpaEntity jpaEntity) {
        if (jpaEntity == null) {
            return null;
        }
        
        return Transaction.builder()
                .id(jpaEntity.getId())
                .accountId(jpaEntity.getAccountId())
                .type(jpaEntity.getType())
                .amount(jpaEntity.getAmount())
                .balanceAfter(jpaEntity.getBalanceAfter())
                .transferId(jpaEntity.getTransferId())
                .reversedTransactionId(jpaEntity.getReversedTransactionId())
                .description(jpaEntity.getDescription())
                .createdAt(jpaEntity.getCreatedAt())
                .build();
    }

    public TransactionJpaEntity toJpa(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        return TransactionJpaEntity.builder()
                .id(transaction.getId()).
                accountId(transaction.getAccountId()).
                type(transaction.getType())
                .amount(transaction.getAmount())
                .balanceAfter(transaction.getBalanceAfter())
                .transferId(transaction.getTransferId())
                .reversedTransactionId(transaction.getReversedTransactionId())
                .description(transaction.getDescription())
                .createdAt(transaction.getCreatedAt())
                .build();

    }
}
