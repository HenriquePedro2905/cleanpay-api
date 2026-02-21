package com.CleanPay.api.infrastructure.config;

import com.CleanPay.api.application.service.AccountService;
import com.CleanPay.api.domain.repository.AccountRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public AccountService accountService(AccountRepository accountRepository) {
        return new AccountService(accountRepository);
    }
}
