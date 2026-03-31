package com.flowpay.dto.response;

import com.flowpay.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class PoolPaymentResponse {
    private String statementMonth;
    private BigDecimal totalDue;
    private LocalDate dueDate;
    private PaymentStatus paymentStatus;
    private boolean paidFromPool;
    private List<FundedByUserResponse> fundedByUsers;
}
