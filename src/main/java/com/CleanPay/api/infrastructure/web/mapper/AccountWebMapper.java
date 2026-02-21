package com.CleanPay.api.infrastructure.web.mapper;

import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.web.dto.AccountRequest;
import com.CleanPay.api.infrastructure.web.dto.AccountResponse;
import com.CleanPay.api.infrastructure.web.dto.BalanceResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class AccountWebMapper {
    public String toDomain(AccountRequest request) {
        return request.holderName();
    }

    public AccountResponse toResponse(Account account) {
        return new AccountResponse(account.getId(), account.getHolder_name(), account.getBalance(), account.getStatus());
    }

    public BalanceResponse toBalanceResponse(UUID id, BigDecimal balance) {
        return new BalanceResponse(id, balance);
    }
}
