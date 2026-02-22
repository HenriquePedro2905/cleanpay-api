package com.CleanPay.api.domain.model;

import com.CleanPay.api.domain.enums.TransactionType;
import com.CleanPay.api.domain.exception.BusinessException;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Builder
public class Account {
    private final UUID id;

    private final String holder_name;

    private BigDecimal balance;

    private String status;

    public void credit(BigDecimal amount) {
        if (!isActive()){
            throw new BusinessException("A conta está bloqueada ou inativa.");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0){
            throw new BusinessException("O valor do depósito deve ser maior que zero.");
        }

        this.balance = this.balance.add(amount);
    }

    public void debit(BigDecimal amount) {
        if (!isActive()){
            throw new BusinessException("A conta está bloqueada ou inativa.");
        }

        if (this.balance.compareTo(amount) < 0) {
            throw new BusinessException("Saldo Insuficente para realizar a operação");
        }

        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("O valor do débito deve ser maior que zero");
        }

        this.balance =  this.balance.subtract(amount);
    }
    public boolean isActive() {
        return this.status.equals("ACTIVE");
    }

    public Transaction createTransaction(BigDecimal amount, TransactionType type, String description) {
        return Transaction.builder()
                .accountId(this.id)
                .balanceAfter(this.balance)
                .amount(amount)
                .type(type)
                .description(description)
                .build();
    }

}
