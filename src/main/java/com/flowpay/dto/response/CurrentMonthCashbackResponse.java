package com.flowpay.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class CurrentMonthCashbackResponse {
    private String month;
    private BigDecimal estimatedContribution;
    private BigDecimal estimatedGrossReturn;
    private BigDecimal estimatedNetCashback;
}
