package com.CleanPay.api.infrastructure.persistence.mapper;

import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.persistence.entity.AccountJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AccountPersistenceMapper {

    public Account toDomain(AccountJpaEntity jpaEntity) {
        if (jpaEntity == null) {
            return null;
        }

        return Account.builder()
                .id(jpaEntity.getId())
                .holder_name(jpaEntity.getHolderName())
                .balance(jpaEntity.getBalance())
                .status(jpaEntity.getStatus())
                .build();
    }

    public AccountJpaEntity toJpa(Account account) {
        if (account == null) {
            return null;
        }

        return AccountJpaEntity.builder()
                .id(account.getId())
                .holderName(account.getHolder_name())
                .balance(account.getBalance())
                .status(account.getStatus())
                .build();
    }
}
