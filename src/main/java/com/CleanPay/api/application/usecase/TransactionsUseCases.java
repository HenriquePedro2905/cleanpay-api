package com.CleanPay.api.application.usecase;

import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.domain.model.Transaction;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface TransactionsUseCases {
    Page<Transaction> getStatement(StatementCommand command);
    void reverse(UUID transactionId);
}
