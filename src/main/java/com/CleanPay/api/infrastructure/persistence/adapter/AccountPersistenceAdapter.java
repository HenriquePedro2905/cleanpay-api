package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.infrastructure.persistence.entity.AccountJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.AccountPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class AccountPersistenceAdapter implements AccountRepository {

    private final SpringDataAccountRepository springDataRepository;
    private final AccountPersistenceMapper mapper;

    @Override
    public Account save(Account account) {
        AccountJpaEntity jpaEntity = mapper.toJpa(account);

        AccountJpaEntity savedEntity = springDataRepository.save(jpaEntity);

        return mapper.toDomain(savedEntity);
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return springDataRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Account> findByIdWithLock(UUID id) {
        return springDataRepository.findByIdWithLock(id).map(mapper::toDomain);
    }

    @Override
    public List<Account> saveAll(List<Account> accounts) {

        List<AccountJpaEntity> entities = accounts.stream().map(mapper::toJpa).toList();

        List<AccountJpaEntity> saved = springDataRepository.saveAll(entities);

        return saved.stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existByid(UUID id) {
        return springDataRepository.existsById(id);
    }


}
