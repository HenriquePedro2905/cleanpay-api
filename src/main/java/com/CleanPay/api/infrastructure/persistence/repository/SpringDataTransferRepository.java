package com.CleanPay.api.infrastructure.persistence.repository;

import com.CleanPay.api.infrastructure.persistence.entity.TransferJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SpringDataTransferRepository extends JpaRepository<TransferJpaEntity, UUID> {
}
