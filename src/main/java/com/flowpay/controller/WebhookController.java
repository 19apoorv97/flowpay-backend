package com.flowpay.controller;

import com.flowpay.dto.request.MandateResultWebhookRequest;
import com.flowpay.dto.request.PaymentResultWebhookRequest;
import com.flowpay.dto.request.SmsWebhookRequest;
import com.flowpay.entity.CardStatement;
import com.flowpay.enums.MandatePullStatus;
import com.flowpay.repository.MandatePullRepository;
import com.flowpay.scheduler.MandatePullScheduler;
import com.flowpay.service.PaymentService;
import com.flowpay.service.StatementService;
import com.flowpay.util.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Webhooks", description = "External system callbacks (no auth required)")
public class WebhookController {

    private final StatementService statementService;
    private final PaymentService paymentService;
    private final MandatePullRepository mandatePullRepository;
    private final MandatePullScheduler mandatePullScheduler;

    @PostMapping("/sms")
    @Operation(summary = "Receive SMS bill notification")
    public ResponseEntity<ApiResponse<Void>> receiveSms(@RequestBody SmsWebhookRequest request) {
        log.info("SMS webhook received for userId={} card=*{}", request.getUserId(), request.getCardLast4());
        CardStatement stmt = statementService.parseSmsBill(request);
        if (stmt != null) {
            statementService.scheduleMandatePull(stmt);
        }
        return ResponseEntity.ok(ApiResponse.success(null, "SMS processed"));
    }

    @PostMapping("/mandate-pull-result")
    @Operation(summary = "NACH mandate pull result callback")
    public ResponseEntity<ApiResponse<Void>> mandatePullResult(@RequestBody MandateResultWebhookRequest request) {
        log.info("Mandate pull webhook: nachRef={} status={}", request.getNachReferenceId(), request.getStatus());
        mandatePullRepository.findByNachReferenceId(request.getNachReferenceId())
                .ifPresentOrElse(pull -> {
                    if ("SUCCESS".equals(request.getStatus())) {
                        mandatePullScheduler.processPull(pull);
                    } else {
                        pull.setRetryCount(pull.getRetryCount() + 1);
                        pull.setStatus(pull.getRetryCount() >= 2
                                ? MandatePullStatus.FAILED : MandatePullStatus.SCHEDULED);
                        mandatePullRepository.save(pull);
                    }
                }, () -> log.warn("No mandate pull found for nachRef={}", request.getNachReferenceId()));

        return ResponseEntity.ok(ApiResponse.success(null, "Mandate pull result processed"));
    }

    @PostMapping("/payment-result")
    @Operation(summary = "Bill payment result callback")
    public ResponseEntity<ApiResponse<Void>> paymentResult(@RequestBody PaymentResultWebhookRequest request) {
        log.info("Payment webhook: bankRef={} status={}", request.getBankReferenceId(), request.getStatus());
        paymentService.handlePaymentWebhook(request);
        return ResponseEntity.ok(ApiResponse.success(null, "Payment result processed"));
    }
}
