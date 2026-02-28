package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.application.usecase.dto.DepositCommand;
import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.application.usecase.dto.WithdrawCommand;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.DepositRequest;
import com.CleanPay.api.infrastructure.web.dto.TransactionResponse;
import com.CleanPay.api.infrastructure.web.dto.WithdrawRequest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Component
public class TransactionWebMapper {
    public DepositCommand toDepositCommand(UUID id, DepositRequest request, UUID idempotencyKey) {
        return new DepositCommand(id, request.amount(), idempotencyKey);
    }

    public WithdrawCommand toWithDrawCommand(UUID id, WithdrawRequest request) {
        return new WithdrawCommand(id, request.amount());
    }

    public TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getType(),
                transaction.getDescription(),
                transaction.getCreatedAt()
        );
    }

    public StatementCommand toStatementCommand(UUID id, LocalDate startDate, LocalDate endDate, int page, int size) {

        OffsetDateTime startOffset = (startDate != null)
                ? startDate.atStartOfDay().atOffset(ZoneOffset.UTC)
                : null;

        OffsetDateTime endOffset = (endDate != null)
                ? endDate.atTime(LocalTime.MAX).atOffset(ZoneOffset.UTC)
                : null;

        Pageable pageable = PageRequest.of(page, size);

        return new StatementCommand(
                id,
                startOffset,
                endOffset,
                pageable
        );
    }
}
