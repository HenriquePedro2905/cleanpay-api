package com.CleanPay.api.application.service;

import com.CleanPay.api.application.usecase.AccountUseCases;
import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.repository.AccountRepository;

import java.math.BigDecimal;
import java.util.UUID;

public class AccountService implements AccountUseCases {
    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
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

    private Account getAccount(UUID id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Conta"));
    }
}
