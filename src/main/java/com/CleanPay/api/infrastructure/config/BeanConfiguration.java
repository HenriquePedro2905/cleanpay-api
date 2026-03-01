package com.CleanPay.api.infrastructure.config;

import com.CleanPay.api.application.port.out.IdempotencyPort;
import com.CleanPay.api.application.service.AccountService;
import com.CleanPay.api.application.service.IdempotencyService;
import com.CleanPay.api.application.service.TransactionService;
import com.CleanPay.api.application.service.TransferService;
import com.CleanPay.api.domain.repository.AccountRepository;
import com.CleanPay.api.domain.repository.TransactionRepository;
import com.CleanPay.api.domain.repository.TransferRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class BeanConfiguration {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper().findAndRegisterModules();
    }

    @Bean
    public AccountService accountService(AccountRepository accountRepository, TransactionService transactionService) {
        return new AccountService(accountRepository, transactionService);
    }

    @Bean
    public TransactionService transactionService(TransactionRepository transactionRepository,
                                                 AccountRepository accountRepository,
                                                 TransferRepository transferRepository){
        return new TransactionService(transactionRepository, accountRepository, transferRepository);
    }

    @Bean
    public TransferService transferService (AccountService accountService,
                           TransactionService transactionService,
                           TransferRepository transferRepository,
                           AccountRepository accountRepository) {
        return new TransferService(transactionService, transferRepository, accountRepository);
    }

    @Bean
    public IdempotencyService idempotencyService(IdempotencyPort idempotencyPort, ObjectMapper objectMapper) {
        return new IdempotencyService(idempotencyPort, objectMapper);
    }
}
