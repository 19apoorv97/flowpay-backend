package com.flowpay.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class BondSummaryResponse {
    private BigDecimal totalInvested;
    private BigDecimal totalCurrentValue;
    private BigDecimal totalAccruedInterest;
    private long activeBonds;
    private long maturedBonds;
}
