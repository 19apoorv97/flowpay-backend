package com.flowpay.entity;

import com.flowpay.enums.PoolStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "pool_account")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PoolAccount {

    @Id
    @Column(name = "id")
    private Long id;

    @Column(name = "total_corpus", precision = 19, scale = 4, nullable = false)
    @Builder.Default
    private BigDecimal totalCorpus = BigDecimal.ZERO;

    @Column(name = "liquid_balance", precision = 19, scale = 4, nullable = false)
    @Builder.Default
    private BigDecimal liquidBalance = BigDecimal.ZERO;

    @Column(name = "invested_balance", precision = 19, scale = 4, nullable = false)
    @Builder.Default
    private BigDecimal investedBalance = BigDecimal.ZERO;

    @Column(name = "liquidity_ratio", precision = 10, scale = 4, nullable = false)
    @Builder.Default
    private BigDecimal liquidityRatio = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private PoolStatus status = PoolStatus.GREEN;

    @Column(name = "last_updated_at")
    private LocalDateTime lastUpdatedAt;
}
