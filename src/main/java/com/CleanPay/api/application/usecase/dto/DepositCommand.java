package com.CleanPay.api.application.usecase.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DepositCommand(
        UUID id,
        BigDecimal amount,
        UUID idempotencyKey
        ) {}
