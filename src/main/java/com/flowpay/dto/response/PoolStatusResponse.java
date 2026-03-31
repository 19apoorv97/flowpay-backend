package com.flowpay.dto.response;

import com.flowpay.enums.PoolStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PoolStatusResponse {
    private BigDecimal totalCorpus;
    private BigDecimal liquidBalance;
    private BigDecimal investedBalance;
    private BigDecimal liquidityRatio;
    private PoolStatus status;
    private LocalDateTime lastUpdatedAt;
}
