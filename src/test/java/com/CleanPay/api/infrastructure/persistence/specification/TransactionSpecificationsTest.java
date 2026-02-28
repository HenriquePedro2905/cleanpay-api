package com.CleanPay.api.infrastructure.persistence.specification;

import com.CleanPay.api.infrastructure.persistence.entity.TransactionJpaEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"unchecked", "rawtypes"})
class TransactionSpecificationsTest {

    @Mock
    private Root<TransactionJpaEntity> root;

    @Mock
    private CriteriaQuery<?> query;

    @Mock
    private CriteriaBuilder criteriaBuilder;

    @Mock
    private Path accountIdPath;

    @Mock
    private Path createdAtPath;

    @Mock
    private Predicate predicate;

    @Test
    @DisplayName("Deve criar specification ignorando datas nulas")
    void shouldCreateSpecificationWithNullDates() {
        UUID accountId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 10);

        when(root.get("accountId")).thenReturn(accountIdPath);
        when(root.get("createdAt")).thenReturn(createdAtPath);
        when(criteriaBuilder.equal(accountIdPath, accountId)).thenReturn(predicate);
        when(criteriaBuilder.desc(createdAtPath)).thenReturn(null);
        when(criteriaBuilder.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<TransactionJpaEntity> spec = TransactionSpecifications.byFilter(accountId, null, null, pageable);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        assertNotNull(result);
        verify(criteriaBuilder, times(1)).equal(accountIdPath, accountId);
        verify(criteriaBuilder, never()).greaterThanOrEqualTo(any(), any(OffsetDateTime.class));
        verify(criteriaBuilder, never()).lessThanOrEqualTo(any(), any(OffsetDateTime.class));
        verify(query, times(1)).orderBy((jakarta.persistence.criteria.Order) any());
        verify(criteriaBuilder, times(1)).and(any(Predicate[].class));
    }

    @Test
    @DisplayName("Deve criar specification com intervalo de datas")
    void shouldCreateSpecificationWithDateRange() {
        UUID accountId = UUID.randomUUID();
        OffsetDateTime startDate = OffsetDateTime.now().minusDays(7);
        OffsetDateTime endDate = OffsetDateTime.now();
        Pageable pageable = PageRequest.of(0, 10);

        when(root.get("accountId")).thenReturn(accountIdPath);
        when(root.get("createdAt")).thenReturn(createdAtPath);
        when(criteriaBuilder.equal(accountIdPath, accountId)).thenReturn(predicate);
        when(criteriaBuilder.greaterThanOrEqualTo((Path) createdAtPath, startDate)).thenReturn(predicate);
        when(criteriaBuilder.lessThanOrEqualTo((Path) createdAtPath, endDate)).thenReturn(predicate);
        when(criteriaBuilder.desc(createdAtPath)).thenReturn(null);
        when(criteriaBuilder.and(any(Predicate[].class))).thenReturn(predicate);

        Specification<TransactionJpaEntity> spec = TransactionSpecifications.byFilter(accountId, startDate, endDate, pageable);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        assertNotNull(result);
        verify(criteriaBuilder, times(1)).equal(accountIdPath, accountId);
        verify(criteriaBuilder, times(1)).greaterThanOrEqualTo((Path) createdAtPath, startDate);
        verify(criteriaBuilder, times(1)).lessThanOrEqualTo((Path) createdAtPath, endDate);
        verify(query, times(1)).orderBy((jakarta.persistence.criteria.Order) any());
        verify(criteriaBuilder, times(1)).and(any(Predicate[].class));
    }
}
