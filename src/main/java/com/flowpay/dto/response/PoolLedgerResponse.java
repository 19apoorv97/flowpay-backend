package com.flowpay.dto.response;

import com.flowpay.enums.PoolLedgerStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class PoolLedgerResponse {
    private UUID id;
    private String userEmail;
    private String userName;
    private BigDecimal depositAmount;
    private LocalDateTime depositedAt;
    private PoolLedgerStatus status;
    private String usedForUserEmail;
    private LocalDateTime usedAt;
}
