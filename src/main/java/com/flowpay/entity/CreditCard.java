package com.flowpay.entity;

import com.flowpay.enums.StatementFetchMethod;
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
@Table(name = "credit_cards")
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditCard {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false, columnDefinition = "VARCHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "bank_name", nullable = false)
    private String bankName;

    @Column(name = "card_nickname")
    private String cardNickname;

    @Column(name = "last_4_digits", nullable = false, length = 4)
    private String last4Digits;

    @Column(name = "billing_cycle_start_day", nullable = false)
    private int billingCycleStartDay;

    @Column(name = "due_day_of_month", nullable = false)
    private int dueDayOfMonth;

    @Column(name = "credit_limit", precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal creditLimit = BigDecimal.ZERO;

    @Column(name = "current_outstanding", precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal currentOutstanding = BigDecimal.ZERO;

    @Column(name = "last_statement_amount", precision = 19, scale = 4)
    @Builder.Default
    private BigDecimal lastStatementAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "statement_fetch_method", nullable = false)
    @Builder.Default
    private StatementFetchMethod statementFetchMethod = StatementFetchMethod.MANUAL;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;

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
