package com.CleanPay.api.infrastructure.persistence.mapper;


import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.persistence.entity.TransferJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class TransferPersistenceMapper {

    public Transfer toDomain(TransferJpaEntity jpaEntity) {
        if (jpaEntity == null) {
            return null;
        }

        return Transfer.builder()
                .id(jpaEntity.getId())
                .sourceAccountId(jpaEntity.getSourceAccountId())
                .targetAccountId(jpaEntity.getTargetAccountId())
                .amount(jpaEntity.getAmount())
                .status(jpaEntity.getStatus())
                .createdAt(jpaEntity.getCreatedAt())
                .build();
    }

    public TransferJpaEntity toJpa(Transfer transfer) {
        if (transfer == null) {
            return null;
        }

        return TransferJpaEntity.builder()
                .id(transfer.getId())
                .sourceAccountId(transfer.getSourceAccountId())
                .targetAccountId(transfer.getTargetAccountId())
                .amount(transfer.getAmount())
                .status(transfer.getStatus())
                .createdAt(transfer.getCreatedAt())
                .build();
    }
}
