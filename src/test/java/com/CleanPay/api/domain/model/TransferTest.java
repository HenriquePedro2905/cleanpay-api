package com.CleanPay.api.domain.model;

import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.exception.BusinessException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransferTest {

    private Transfer buildTransfer(TransferStatus status) {
        return Transfer.builder()
                .id(UUID.randomUUID())
                .sourceAccountId(UUID.randomUUID())
                .targetAccountId(UUID.randomUUID())
                .amount(new BigDecimal("200.00"))
                .status(status)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("reverse — Reverter status da transferência")
    class Reverse {

        @Test
        @DisplayName("Deve alterar o status para REVERSED quando a transferência está COMPLETED")
        void shouldSetStatusToReversed() {
            Transfer transfer = buildTransfer(TransferStatus.COMPLETED);

            transfer.reverse();

            assertEquals(TransferStatus.REVERSED, transfer.getStatus());
        }

        @Test
        @DisplayName("Deve lançar BusinessException quando a transferência já está REVERSED")
        void shouldThrowWhenAlreadyReversed() {
            Transfer transfer = buildTransfer(TransferStatus.REVERSED);

            BusinessException exception = assertThrows(
                    BusinessException.class,
                    () -> transfer.reverse()
            );

            assertEquals("Esta transferência já foi estornada.", exception.getMessage());
        }
    }
}
