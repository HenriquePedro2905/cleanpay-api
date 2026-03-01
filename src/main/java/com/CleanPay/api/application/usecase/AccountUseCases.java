package com.CleanPay.api.application.usecase;

import com.CleanPay.api.application.usecase.dto.DepositCommand;
import com.CleanPay.api.application.usecase.dto.WithdrawCommand;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.model.Transaction;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountUseCases {
    Account create (String holderName);
    BigDecimal getBalance(UUID id);
    Transaction deposit(DepositCommand command);
    Transaction withdraw(WithdrawCommand command);
    void blockAccount(UUID id);
    void activateAccount(UUID id);
}
