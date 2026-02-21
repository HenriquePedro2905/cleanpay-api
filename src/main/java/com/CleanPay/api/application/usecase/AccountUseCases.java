package com.CleanPay.api.application.usecase;

import com.CleanPay.api.domain.model.Account;

import java.math.BigDecimal;
import java.util.UUID;

public interface AccountUseCases {
    Account create (String holderName);
    BigDecimal getBalance(UUID idd);
}
