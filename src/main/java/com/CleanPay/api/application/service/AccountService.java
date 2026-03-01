package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.application.usecase.dto.DepositCommand;
import com.CleanPay.api.application.usecase.dto.WithdrawCommand;
import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.repository.AccountRepository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

public class AccountService implements AccountUseCases {
    private final AccountRepository accountRepository;
    private final TransactionService transactionService;

    public AccountService(AccountRepository accountRepository, TransactionService transactionService) {
        this.accountRepository = accountRepository;
        this.transactionService = transactionService;
    }


    @Override
    public Account create(String holderName) {
        if (holderName == null || holderName.isBlank()) {
            throw new BusinessException("O nome do titular é obrigatório");
        }

        Account newAccount = Account.builder()
                .holder_name(holderName)
                .balance(BigDecimal.ZERO)
                .status(AccountStatus.ACTIVE)
                .build();

        return accountRepository.save(newAccount);
    }

    @Override
    public BigDecimal getBalance(UUID id) {
        return getAccount(id).getBalance();
    }

    @Transactional
    @Override
    public Transaction deposit(DepositCommand command) {
        Account account = getAccountWithLock(command.id());

        account.credit(command.amount());
        accountRepository.save(account);

        return transactionService.register(account, command.amount(), TransactionType.DEPOSIT, "Depósito");
    }

    @Override
    @Transactional
    public Transaction withdraw(WithdrawCommand command) {
        Account account = getAccountWithLock(command.id());

        account.debit(command.amount());

        accountRepository.save(account);

        return transactionService.register(account, command.amount(), TransactionType.WITHDRAWAL, "Saque");
    }

    @Override
    public void blockAccount(UUID id) {
        Account account = getAccount(id);
        account.block();

        this.accountRepository.save(account);
    }

    @Override
    public void activateAccount(UUID id) {
        Account account = getAccount(id);
        account.activate();

        this.accountRepository.save(account);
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
