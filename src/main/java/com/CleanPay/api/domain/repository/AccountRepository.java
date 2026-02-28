package com.CleanPay.api.domain.repository;

import com.CleanPay.api.domain.model.Account;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountRepository {
    Account save(Account account);
    Optional<Account> findById(UUID id);
    Optional<Account> findByIdWithLock(UUID id);
    List<Account> saveAll(List<Account> accounts);
    boolean existByid(UUID id);
}
