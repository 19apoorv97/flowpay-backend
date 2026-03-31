package com.flowpay.dto.response;

import com.flowpay.enums.StatementFetchMethod;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class CardResponse {
    private UUID id;
    private String bankName;
    private String cardNickname;
    private String last4Digits;
    private int billingCycleStartDay;
    private int dueDayOfMonth;
    private BigDecimal creditLimit;
    private BigDecimal currentOutstanding;
    private BigDecimal lastStatementAmount;
    private StatementFetchMethod statementFetchMethod;
    private boolean isActive;
    private LocalDateTime createdAt;
}
