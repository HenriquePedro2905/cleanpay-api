package com.CleanPay.api.domain.repository;

import com.CleanPay.api.domain.model.Transfer;

import java.util.Optional;
import java.util.UUID;

public interface TransferRepository {
    Transfer save(Transfer transfer);
    Optional<Transfer> findById(UUID id);
}
