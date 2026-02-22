package com.CleanPay.api.infrastructure.config;

import com.CleanPay.api.application.service.AccountService;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public AccountService accountService(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        return new AccountService(accountRepository, transactionRepository);
    }
}
