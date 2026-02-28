package com.CleanPay.api.infrastructure.web.dto;

import com.CleanPay.api.domain.enums.TransactionType;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record TransactionResponse (
        UUID transactionId,
        BigDecimal amount,
        BigDecimal balanceAfter,
        TransactionType type,
        String description,
        OffsetDateTime createdAt
){}
