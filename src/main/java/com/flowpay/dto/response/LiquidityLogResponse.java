package com.flowpay.dto.response;

import com.flowpay.enums.PoolStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class LiquidityLogResponse {
    private LocalDateTime recordedAt;
    private BigDecimal liquidityRatio;
    private PoolStatus status;
    private BigDecimal liquidBalance;
    private BigDecimal investedBalance;
    private BigDecimal totalCorpus;
}
