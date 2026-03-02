package com.CleanPay.api.infrastructure.persistence.adapter;

import com.CleanPay.api.domain.enums.AccountStatus;
import com.CleanPay.api.domain.model.Account;
import com.CleanPay.api.infrastructure.persistence.entity.AccountJpaEntity;
import com.CleanPay.api.infrastructure.persistence.mapper.AccountPersistenceMapper;
import com.CleanPay.api.infrastructure.persistence.repository.SpringDataAccountRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountPersistenceAdapterTest {

    @Mock
    private SpringDataAccountRepository springDataRepository;

    @Mock
    private AccountPersistenceMapper mapper;

    @InjectMocks
    private AccountPersistenceAdapter adapter;

    private Account buildDomainAccount(UUID id) {
        return Account.builder()
                .id(id)
                .holder_name("Pedro Silva")
                .balance(new BigDecimal("500.00"))
                .status(AccountStatus.ACTIVE)
                .build();
    }

    private AccountJpaEntity buildJpaEntity(UUID id) {
        return AccountJpaEntity.builder()
                .id(id)
                .holderName("Pedro Silva")
                .balance(new BigDecimal("500.00"))
                .status(AccountStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("save — Deve mapear para JPA, salvar e retornar domínio mapeado")
    void shouldSaveAndReturnMappedDomainAccount() {
        UUID id = UUID.randomUUID();
        Account domainAccount = buildDomainAccount(id);
        AccountJpaEntity jpaEntity = buildJpaEntity(id);

        when(mapper.toJpa(domainAccount)).thenReturn(jpaEntity);
        when(springDataRepository.save(jpaEntity)).thenReturn(jpaEntity);
        when(mapper.toDomain(jpaEntity)).thenReturn(domainAccount);

        Account result = adapter.save(domainAccount);

        assertNotNull(result);
        assertEquals(id, result.getId());
        verify(mapper).toJpa(domainAccount);
        verify(springDataRepository).save(jpaEntity);
        verify(mapper).toDomain(jpaEntity);
    }

    @Test
    @DisplayName("findById — Deve retornar Optional<Account> mapeado quando encontrado")
    void shouldReturnOptionalMappedAccountWhenFoundById() {
        UUID id = UUID.randomUUID();
        AccountJpaEntity jpaEntity = buildJpaEntity(id);
        Account domainAccount = buildDomainAccount(id);

        when(springDataRepository.findById(id)).thenReturn(Optional.of(jpaEntity));
        when(mapper.toDomain(jpaEntity)).thenReturn(domainAccount);

        Optional<Account> result = adapter.findById(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().getId());
        verify(springDataRepository).findById(id);
    }

    @Test
    @DisplayName("findById — Deve retornar Optional.empty() quando não encontrado")
    void shouldReturnEmptyOptionalWhenNotFoundById() {
        UUID id = UUID.randomUUID();

        when(springDataRepository.findById(id)).thenReturn(Optional.empty());

        Optional<Account> result = adapter.findById(id);

        assertTrue(result.isEmpty());
        verify(springDataRepository).findById(id);
        verify(mapper, never()).toDomain(any(AccountJpaEntity.class));
    }

    @Test
    @DisplayName("findByIdWithLock — Deve delegar ao repository e mapear resultado")
    void shouldDelegateFindByIdWithLockToRepository() {
        UUID id = UUID.randomUUID();
        AccountJpaEntity jpaEntity = buildJpaEntity(id);
        Account domainAccount = buildDomainAccount(id);

        when(springDataRepository.findByIdWithLock(id)).thenReturn(Optional.of(jpaEntity));
        when(mapper.toDomain(jpaEntity)).thenReturn(domainAccount);

        Optional<Account> result = adapter.findByIdWithLock(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().getId());
        verify(springDataRepository).findByIdWithLock(id);
    }

    @Test
    @DisplayName("saveAll — Deve mapear lista para JPA, salvar e retornar lista de domínio")
    void shouldSaveAllAccountsAndReturnMappedList() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();

        Account domain1 = buildDomainAccount(id1);
        Account domain2 = buildDomainAccount(id2);
        AccountJpaEntity jpa1 = buildJpaEntity(id1);
        AccountJpaEntity jpa2 = buildJpaEntity(id2);

        when(mapper.toJpa(domain1)).thenReturn(jpa1);
        when(mapper.toJpa(domain2)).thenReturn(jpa2);
        when(springDataRepository.saveAll(List.of(jpa1, jpa2))).thenReturn(List.of(jpa1, jpa2));
        when(mapper.toDomain(jpa1)).thenReturn(domain1);
        when(mapper.toDomain(jpa2)).thenReturn(domain2);

        List<Account> result = adapter.saveAll(List.of(domain1, domain2));

        assertEquals(2, result.size());
        verify(springDataRepository).saveAll(List.of(jpa1, jpa2));
    }

    @Test
    @DisplayName("existByid — Deve delegar ao springDataRepository.existsById")
    void shouldDelegateExistByIdToRepository() {
        UUID id = UUID.randomUUID();

        when(springDataRepository.existsById(id)).thenReturn(true);

        assertTrue(adapter.existByid(id));
        verify(springDataRepository).existsById(id);
    }

    @Test
    @DisplayName("existByid — Deve retornar false quando a conta não existe")
    void shouldReturnFalseWhenAccountDoesNotExist() {
        UUID id = UUID.randomUUID();

        when(springDataRepository.existsById(id)).thenReturn(false);

        assertFalse(adapter.existByid(id));
        verify(springDataRepository).existsById(id);
    }
}
