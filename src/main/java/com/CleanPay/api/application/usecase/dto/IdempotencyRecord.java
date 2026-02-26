package com.CleanPay.api.application.usecase.dto;

import com.CleanPay.api.domain.enums.TransactionType;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.UUID;

public record IdempotencyRecord(
        UUID id,
        UUID key,
        TransactionType transactionType,
        UUID resourceId,
        JsonNode responseBody,
        Integer responseStatus
){}
