package com.CleanPay.api.domain.model;

import com.CleanPay.api.domain.enums.TransferStatus;
import com.CleanPay.api.domain.exception.BusinessException;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class Transfer {
    private final UUID id;
    private final UUID sourceAccountId;
    private final UUID targetAccountId;
    private final BigDecimal amount;
    private TransferStatus status;
    private final OffsetDateTime createdAt;

    public void reverse() {
        if (this.status == TransferStatus.REVERSED) {
            throw new BusinessException("Esta transferência já foi estornada.");
        }
        this.status = TransferStatus.REVERSED;
    }
}
