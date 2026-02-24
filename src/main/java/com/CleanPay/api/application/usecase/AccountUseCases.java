package com.CleanPay.api.application.usecase;

import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;
import com.CleanPay.api.domain.model.Transfer;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountUseCases {
    Account create (String holderName);
    BigDecimal getBalance(UUID idd);
    Transaction deposit(UUID id, BigDecimal amount);
    Transaction withdraw(UUID id, BigDecimal amount);
}
