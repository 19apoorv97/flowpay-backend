package com.flowpay.dto.response;

import com.flowpay.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class StatementResponse {
    private UUID id;
    private UUID cardId;
    private String cardNickname;
    private String bankName;
    private String last4Digits;
    private String statementMonth;
    private BigDecimal totalDue;
    private BigDecimal minimumDue;
    private BigDecimal totalSpend;
    private LocalDate statementDate;
    private LocalDate dueDate;
    private PaymentStatus paymentStatus;
    private LocalDateTime paidAt;
    private boolean paidFromPool;
}
