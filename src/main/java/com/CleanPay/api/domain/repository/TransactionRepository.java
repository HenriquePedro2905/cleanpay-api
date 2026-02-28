package com.CleanPay.api.domain.repository;

import com.CleanPay.api.domain.model.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface TransactionRepository {
    Transaction save(Transaction transaction);
    Page<Transaction> findByFilters(
            UUID accountId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Pageable pageable
    );
}
