package com.flowpay.dto.response;

import com.flowpay.enums.PoolLedgerStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class PoolContributionResponse {
    private UUID id;
    private BigDecimal depositAmount;
    private LocalDateTime depositedAt;
    private PoolLedgerStatus status;
    private String fundedUserMaskedName;
    private BigDecimal fundedBillAmount;
    private LocalDateTime usedAt;
}
