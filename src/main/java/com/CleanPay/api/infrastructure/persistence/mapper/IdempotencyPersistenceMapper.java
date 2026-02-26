package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;
import com.CleanPay.api.infrastructure.persistence.entity.IdempotencyJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class IdempotencyPersistenceMapper {
    public IdempotencyRecord toRecord(IdempotencyJpaEntity jpaEntity) {
        return new IdempotencyRecord(
                jpaEntity.getId(),
                jpaEntity.getKey(),
                jpaEntity.getTransactionType(),
                jpaEntity.getResourceId(),
                jpaEntity.getResponseBody(),
                jpaEntity.getResponseStatus()
        );
    }

    public IdempotencyJpaEntity toJpa(IdempotencyRecord record) {
        return IdempotencyJpaEntity.builder()
                .id(record.id())
                .key(record.key())
                .transactionType(record.transactionType())
                .resourceId(record.resourceId())
                .responseStatus(record.responseStatus())
                .responseBody(record.responseBody())
                .build();
    }
}
