package com.CleanPay.api.domain.repository;

import com.CleanPay.api.domain.model.Transfer;

public interface TransferRepository {
    Transfer save(Transfer transfer);
}
