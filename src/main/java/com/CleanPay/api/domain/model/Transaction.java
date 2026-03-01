package com.CleanPay.api.domain.model;

import com.CleanPay.api.domain.enums.TransactionType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
public class Transaction {
    private final UUID id;
    private final UUID accountId;
    private final TransactionType type;
    private final BigDecimal amount;
    private final BigDecimal balanceAfter;
    private final UUID transferId;
    private final UUID reversedTransactionId;
    private final String description;
    private final OffsetDateTime createdAt;
}
