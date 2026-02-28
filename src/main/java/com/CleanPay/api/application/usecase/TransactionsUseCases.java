package com.CleanPay.api.application.usecase;

import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.domain.model.Transaction;
import org.springframework.data.domain.Page;

public interface TransactionsUseCases {
    Page<Transaction> getStatement(StatementCommand command);

}
