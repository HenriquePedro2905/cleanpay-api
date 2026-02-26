package com.CleanPay.api.infrastructure.persistence.repository;

import com.CleanPay.api.infrastructure.persistence.entity.IdempotencyJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringDataIdempotencyRepository extends JpaRepository<IdempotencyJpaEntity, UUID> {
    Optional<IdempotencyJpaEntity> findByKey(UUID key);
}
