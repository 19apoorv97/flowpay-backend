package com.flowpay.dto.response;

import com.flowpay.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
public class UpcomingBillResponse {
    private String cardNickname;
    private String bankName;
    private String last4Digits;
    private LocalDate dueDate;
    private BigDecimal amount;
    private PaymentStatus status;
}
