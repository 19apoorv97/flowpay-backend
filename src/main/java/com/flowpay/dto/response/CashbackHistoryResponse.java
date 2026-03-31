package com.flowpay.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class CashbackHistoryResponse {
    private UUID id;
    private String month;
    private BigDecimal avgContribution;
    private BigDecimal grossReturn;
    private BigDecimal platformFee;
    private BigDecimal netCashback;
    private LocalDateTime creditedAt;
}
