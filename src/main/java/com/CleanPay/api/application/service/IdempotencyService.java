package com.CleanPay.api.application.service;

import com.CleanPay.api.application.exception.IdempotencyConflictException;
import com.CleanPay.api.application.port.out.IdempotencyPort;
import com.CleanPay.api.application.usecase.dto.IdempotencyRecord;
import com.CleanPay.api.domain.enums.TransactionType;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

public class IdempotencyService {
    private final IdempotencyPort idempotencyPort;
    private final ObjectMapper objectMapper;

    public IdempotencyService(IdempotencyPort idempotencyPort, ObjectMapper objectMapper) {
        this.idempotencyPort = idempotencyPort;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void checkAndLock(UUID key, TransactionType type) {
        if (key == null) {
            return;
        }

        idempotencyPort.findByKey(key).ifPresent(record -> {
            throw new IdempotencyConflictException(record.responseBody());
        });

        var record = new IdempotencyRecord(null, key, type, null, null, null);
        idempotencyPort.save(record);
    }

    public void saveResult(UUID key, UUID resourceId, Object responsePayload, int responseStatus) {
        if (key == null) {
            return;
        }

        JsonNode responseBody = objectMapper.valueToTree(responsePayload);

        idempotencyPort.findByKey(key).ifPresent(record -> {
            var updated = new IdempotencyRecord(
                    record.id(),
                    record.key(),
                    record.transactionType(),
                    resourceId,
                    responseBody,
                    responseStatus
            );
            idempotencyPort.save(updated);
        });
    }
}
