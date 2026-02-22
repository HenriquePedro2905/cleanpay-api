package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

public class AccountService implements AccountUseCases {
    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    public Account create(String holderName) {
        if (holderName == null || holderName.isBlank()) {
            throw new BusinessException("O nome do titular é obrigatório");
        }

        Account newAccount = Account.builder()
                .holder_name(holderName)
                .balance(BigDecimal.ZERO)
                .status("ACTIVE")
                .build();

        return accountRepository.save(newAccount);
    }

    @Override
    public BigDecimal getBalance(UUID id) {
        return getAccount(id).getBalance();
    }

    @Transactional
    @Override
    public Transaction deposit(UUID id, BigDecimal amount) {
        Account account = getAccountWithLock(id);

        account.credit(amount);
        accountRepository.save(account);

        Transaction tr = account.createTransaction(amount, TransactionType.DEPOSIT, "Depósito");
        return transactionRepository.save(tr);
    }

    @Override
    @Transactional
    public Transaction withdraw(UUID id, BigDecimal amount) {
        Account account = getAccountWithLock(id);

        account.debit(amount);

        accountRepository.save(account);

        Transaction tr = account.createTransaction(amount, TransactionType.WITHDRAWAL, "Saque");
        return transactionRepository.save(tr);
    }

    private Account getAccount(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta"));
    }

    private Account getAccountWithLock(UUID id) {
        return accountRepository.findByIdWithLock(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta"));
    }
}
