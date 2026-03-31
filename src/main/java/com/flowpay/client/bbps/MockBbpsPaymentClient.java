package com.flowpay.client.bbps;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@Primary
@Slf4j
public class MockBbpsPaymentClient implements BbpsPaymentClient {

    @Override
    public BillPaymentResult payBill(String last4Digits, String bankName, BigDecimal amount) {
        String ref = "BBPS-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        log.info("Mock BBPS: pay ₹{} for card *{} ({}) → ref={}", amount, last4Digits, bankName, ref);
        return BillPaymentResult.builder()
                .bankRef(ref)
                .status("SUCCESS")
                .build();
    }
}
