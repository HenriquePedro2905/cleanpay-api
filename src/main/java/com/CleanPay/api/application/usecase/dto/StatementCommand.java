package com.CleanPay.api.application.usecase.dto;

import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.UUID;

public record StatementCommand(
        UUID accountId,
        OffsetDateTime startDate,
        OffsetDateTime endDate,
        Pageable pageable
        ) {
}
