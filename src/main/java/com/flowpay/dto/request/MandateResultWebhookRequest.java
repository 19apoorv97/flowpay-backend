package com.flowpay.dto.request;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class MandateResultWebhookRequest {
    private String nachReferenceId;
    private String status;
    private BigDecimal amount;
    private LocalDateTime executedAt;
}
