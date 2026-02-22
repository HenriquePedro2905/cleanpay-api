package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.infrastructure.web.dto.DepositRequest;
import com.CleanPay.api.infrastructure.web.dto.TransactionResponse;
import com.CleanPay.api.infrastructure.web.dto.WithdrawRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class TransactionWebMapper {
    public BigDecimal toAmount(DepositRequest request) {
        return request.amount();
    }

    public BigDecimal toAmount(WithdrawRequest request) {
        return request.amount();
    }

    public TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getType(),
                transaction.getCreatedAt()
        );
    }
}
