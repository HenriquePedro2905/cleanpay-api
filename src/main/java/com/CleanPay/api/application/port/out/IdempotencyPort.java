package com.CleanPay.api.application.port.out;

import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;

import java.util.Optional;
import java.util.UUID;

public interface IdempotencyPort {
    void save(IdempotencyRecord record);
    Optional<IdempotencyRecord> findByKey(UUID key);
}
