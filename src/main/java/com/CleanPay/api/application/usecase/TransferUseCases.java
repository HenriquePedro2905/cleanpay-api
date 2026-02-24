package com.CleanPay.api.application.usecase;

import com.CleanPay.api.application.usecase.dto.TransferCommand;
import com.CleanPay.api.domain.model.Transfer;

import java.math.BigDecimal;
import java.util.UUID;

public interface TransferUseCases {
    Transfer create(TransferCommand command);
}
