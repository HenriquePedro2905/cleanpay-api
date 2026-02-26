package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.application.usecase.dto.TransferCommand;
import com.CleanPay.api.domain.model.Transfer;
import com.CleanPay.api.infrastructure.web.dto.TransferRequest;
import com.CleanPay.api.infrastructure.web.dto.TransferResponse;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TransferWebMapper {
    public TransferCommand toCommand(TransferRequest request) {
        return new TransferCommand(
                request.sourceAccountId(),
                request.targetAccountId(),
                request.amount()
                );
    }

    public TransferResponse toResponse(Transfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getSourceAccountId(),
                transfer.getTargetAccountId(),
                transfer.getAmount(),
                transfer.getStatus(),
                transfer.getCreatedAt()
        );
    }
}
