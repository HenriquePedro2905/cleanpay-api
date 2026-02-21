package com.CleanPay.api.application.service;

import com.CleanPay.api.domain.exception.BusinessException;
import com.CleanPay.api.domain.exception.ResourceNotFoundException;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.domain.repository.AccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    @Nested
    @DisplayName("Criar conta")
    class CreateAccount {

        @Test
        @DisplayName("Deve criar conta com nome válido, balance = 0.00 e status = ACTIVE")
        void shouldCreateAccountWithValidName() {
            String holderName = "Pedro Silva";
            UUID generatedId = UUID.randomUUID();

            when(accountRepository.save(any(Account.class))).thenAnswer(invocation -> {
                Account input = invocation.getArgument(0);
                return Account.builder()
                        .id(generatedId)
                        .holder_name(input.getHolder_name())
                        .balance(input.getBalance())
                        .status(input.getStatus())
                        .build();
            });

            Account result = accountService.create(holderName);

            assertNotNull(result);
            assertEquals(generatedId, result.getId());
            assertEquals(holderName, result.getHolder_name());
            assertEquals(0, BigDecimal.ZERO.compareTo(result.getBalance()));
            assertEquals("ACTIVE", result.getStatus());
            verify(accountRepository, times(1)).save(any(Account.class));
        }

        @Test
        @DisplayName("Deve criar múltiplas contas com IDs únicos e saldo zero")
        void shouldCreateMultipleAccountsWithUniqueIds() {
            UUID id1 = UUID.randomUUID();
            UUID id2 = UUID.randomUUID();

            when(accountRepository.save(any(Account.class)))
                    .thenAnswer(invocation -> {
                        Account input = invocation.getArgument(0);
                        return Account.builder()
                                .id(id1)
                                .holder_name(input.getHolder_name())
                                .balance(input.getBalance())
                                .status(input.getStatus())
                                .build();
                    })
                    .thenAnswer(invocation -> {
                        Account input = invocation.getArgument(0);
                        return Account.builder()
                                .id(id2)
                                .holder_name(input.getHolder_name())
                                .balance(input.getBalance())
                                .status(input.getStatus())
                                .build();
                    });

            Account account1 = accountService.create("Maria");
            Account account2 = accountService.create("João");

            assertNotEquals(account1.getId(), account2.getId());
            assertEquals(0, BigDecimal.ZERO.compareTo(account1.getBalance()));
            assertEquals(0, BigDecimal.ZERO.compareTo(account2.getBalance()));
            verify(accountRepository, times(2)).save(any(Account.class));
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando holderName for nulo")
        void shouldThrowExceptionWhenHolderNameIsNull() {
            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> accountService.create(null)
            );

            assertEquals("O nome do titular é obrigatório", exception.getMessage());
            verify(accountRepository, never()).save(any());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando holderName for vazio")
        void shouldThrowExceptionWhenHolderNameIsBlank() {
            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> accountService.create("   ")
            );

            assertEquals("O nome do titular é obrigatório", exception.getMessage());
            verify(accountRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Consultar saldo")
    class GetBalance {

        @Test
        @DisplayName("Deve retornar saldo correto de conta existente")
        void shouldReturnBalanceForExistingAccount() {
            UUID accountId = UUID.randomUUID();
            BigDecimal expectedBalance = new BigDecimal("150.75");

            Account account = Account.builder()
                    .id(accountId)
                    .holder_name("Pedro")
                    .balance(expectedBalance)
                    .status("ACTIVE")
                    .build();

            when(accountRepository.findById(accountId)).thenReturn(Optional.of(account));

            BigDecimal result = accountService.getBalance(accountId);

            assertEquals(0, expectedBalance.compareTo(result));
            verify(accountRepository, times(1)).findById(accountId);
        }

        @Test
        @DisplayName("Deve lançar ResourceNotFoundException para conta inexistente")
        void shouldThrowExceptionWhenAccountNotFound() {
            UUID invalidId = UUID.randomUUID();

            when(accountRepository.findById(invalidId)).thenReturn(Optional.empty());

            assertThrows(
                    ResourceNotFoundException.class,
                    () -> accountService.getBalance(invalidId)
            );

            verify(accountRepository, times(1)).findById(invalidId);
        }
    }
}
