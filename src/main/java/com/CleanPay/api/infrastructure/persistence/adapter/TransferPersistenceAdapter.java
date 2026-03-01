package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.domain.repository.TransferRepository;
import com.CleanPay.api.infrastructure.persistence.entity.TransferJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.TransferPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataTransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class TransferPersistenceAdapter implements TransferRepository {

    private final SpringDataTransferRepository springDataRepository;
    private final TransferPersistenceMapper mapper;

    @Override
    public Transfer save(Transfer transfer) {
        TransferJpaEntity transferJpaEntity = mapper.toJpa(transfer);

        TransferJpaEntity savedEntity = springDataRepository.save(transferJpaEntity);

        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Transfer> findById(UUID id) {
        return springDataRepository.findById(id).map(mapper::toDomain);
    }
}
