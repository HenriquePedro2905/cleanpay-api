package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.TransactionsUseCases;
import com.CleanPay.api.application.usecase.dto.StatementCommand;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.UUID;


public class TransactionService implements TransactionsUseCases {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    public TransactionService(TransactionRepository transactionRepository, AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
    }

    @Override
    public Page<Transaction> getStatement(StatementCommand command) {
        if (!accountRepository.existByid(command.accountId())) {
            throw new ResourceNotFoundException("Conta");
        }

        if (command.startDate() != null && command.endDate() != null && command.startDate().isAfter(command.endDate())) {
            throw new BusinessException("A data de início não pode ser posterior à data de fim.");
        }

        Page<Transaction> transactions = this.transactionRepository.findByFilters(
                command.accountId(),
                command.startDate(),
                command.endDate(),
                command.pageable()
        );
        return transactions;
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
