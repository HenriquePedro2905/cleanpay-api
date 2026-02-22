package com.CleanPay.api.infrastructure.web.dto;

import java.math.BigDecimal;

public record WithdrawRequest(BigDecimal amount) {
}
