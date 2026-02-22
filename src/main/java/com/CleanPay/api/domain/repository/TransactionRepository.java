package com.CleanPay.api.domain.repository;

import com.CleanPay.api.domain.model.Transaction;

public interface TransactionRepository {
    Transaction save(Transaction transaction);
}
