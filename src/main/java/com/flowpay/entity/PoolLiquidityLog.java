package com.flowpay.entity;

import com.flowpay.enums.PoolStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "pool_liquidity_log")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PoolLiquidityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false, columnDefinition = "VARCHAR(36)")
    private UUID id;

    @Column(name = "liquidity_ratio", precision = 10, scale = 4, nullable = false)
    private BigDecimal liquidityRatio;

    @Column(name = "liquid_balance", precision = 19, scale = 4, nullable = false)
    private BigDecimal liquidBalance;

    @Column(name = "invested_balance", precision = 19, scale = 4, nullable = false)
    private BigDecimal investedBalance;

    @Column(name = "total_corpus", precision = 19, scale = 4, nullable = false)
    private BigDecimal totalCorpus;

    @Enumerated(EnumType.STRING)
    @Column(name = "pool_status", nullable = false)
    private PoolStatus poolStatus;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;
}
