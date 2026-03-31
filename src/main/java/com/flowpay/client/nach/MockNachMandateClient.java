package com.flowpay.client.nach;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Component
@Primary
@Slf4j
public class MockNachMandateClient implements NachMandateClient {

    @Override
    public MandateSetupResult setupMandate(UUID userId, String bankAccountNumber) {
        String ref = "NACH-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("Mock NACH: setup mandate for user {} → ref={}", userId, ref);
        return MandateSetupResult.builder()
                .mandateRef(ref)
                .status("SUCCESS")
                .build();
    }

    @Override
    public MandatePullResult pullFunds(String mandateRef, BigDecimal amount, LocalDate date) {
        String ref = "NACH-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("Mock NACH: pull ₹{} on {} for mandate {} → ref={}", amount, date, mandateRef, ref);
        return MandatePullResult.builder()
                .nachRef(ref)
                .status("SUCCESS")
                .build();
    }
}
