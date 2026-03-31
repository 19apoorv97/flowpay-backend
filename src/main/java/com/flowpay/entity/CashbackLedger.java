package com.flowpay.entity;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cashback_ledger")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CashbackLedger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false, columnDefinition = "VARCHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "month", nullable = false, length = 7)
    private String month;

    @Column(name = "avg_pool_contribution", precision = 19, scale = 4, nullable = false)
    private BigDecimal avgPoolContribution;

    @Column(name = "gross_bond_return_share", precision = 19, scale = 4, nullable = false)
    private BigDecimal grossBondReturnShare;

    @Column(name = "platform_fee_deducted", precision = 19, scale = 4, nullable = false)
    private BigDecimal platformFeeDeducted;

    @Column(name = "net_cashback", precision = 19, scale = 4, nullable = false)
    private BigDecimal netCashback;

    @Column(name = "credited_to_wallet", nullable = false)
    @Builder.Default
    private boolean creditedToWallet = false;

    @Column(name = "credited_at")
    private LocalDateTime creditedAt;

    @CreatedDate
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @CreatedBy
    @Column(name = "created_by", updatable = false)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by")
    private String updatedBy;
}
