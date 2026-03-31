package com.flowpay.dto.request;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PaymentResultWebhookRequest {
    private String bankReferenceId;
    private String status;
    private LocalDateTime completedAt;
}
