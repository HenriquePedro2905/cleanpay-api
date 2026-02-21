package com.CleanPay.api.domain.model;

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

}
