package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.application.port.out.IdempotencyPort;
import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;
import com.CleanPay.api.infrastructure.persistence.entity.IdempotencyJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.IdempotencyPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataIdempotencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IdempotencyAdapter implements IdempotencyPort {

    private final SpringDataIdempotencyRepository springDataRepository;
    private final IdempotencyPersistenceMapper mapper;

    @Override
    public Optional<IdempotencyRecord> findByKey(UUID key) {
        return springDataRepository.findByKey(key).map(mapper::toRecord);
    }

    @Override
    public void save(IdempotencyRecord record) {
        IdempotencyJpaEntity entity = mapper.toJpa(record);
        springDataRepository.save(entity);
    }
}
