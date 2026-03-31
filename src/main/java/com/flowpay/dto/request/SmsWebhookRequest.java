package com.flowpay.dto.request;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class SmsWebhookRequest {
    private UUID userId;
    private String cardLast4;
    private String smsText;
    private LocalDateTime receivedAt;
}
