package com.flowpay.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class EarningsSummaryResponse {
    private String month;
    private BigDecimal totalBondReturns;
    private BigDecimal totalCashbackPaid;
    private BigDecimal platformSpread;
    private long userCount;
}
