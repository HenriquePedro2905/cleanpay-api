package com.CleanPay.api.application.service;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.TransactionRepository;

import java.math.BigDecimal;
import java.util.UUID;


public class TransactionService {

    private final TransactionRepository transactionRepository;

    public TransactionService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }


    public Transaction register(Account account, BigDecimal amount, TransactionType type, String description) {
        return this.transactionRepository.save(
                Transaction.builder()
                        .accountId(account.getId())
                        .balanceAfter(account.getBalance())
                        .amount(amount)
                        .type(type)
                        .description(description)
                        .build()
        );
    }

    public Transaction register(Account account, BigDecimal amount, TransactionType type, String description, UUID transferId) {
        return this.transactionRepository.save(
                Transaction.builder()
                        .accountId(account.getId())
                        .balanceAfter(account.getBalance())
                        .amount(amount)
                        .type(type)
                        .description(description)
                        .transferId(transferId)
                        .build()
        );
    }
}
