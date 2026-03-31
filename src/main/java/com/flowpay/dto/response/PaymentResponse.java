package com.flowpay.dto.response;

import com.flowpay.enums.PaymentMethod;
import com.flowpay.enums.TransactionStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
public class PaymentResponse {
    private UUID id;
    private UUID statementId;
    private String statementMonth;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private String bankReferenceId;
    private TransactionStatus status;
    private LocalDateTime initiatedAt;
    private LocalDateTime completedAt;
}
