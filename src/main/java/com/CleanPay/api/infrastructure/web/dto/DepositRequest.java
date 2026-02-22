package com.CleanPay.api.infrastructure.web.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DepositRequest(BigDecimal amount) {
}
