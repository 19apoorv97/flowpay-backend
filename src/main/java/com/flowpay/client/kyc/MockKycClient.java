package com.flowpay.client.kyc;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Primary
@Slf4j
public class MockKycClient implements KycClient {

    @Override
    public KycResult verifyKyc(UUID userId, String panNumber) {
        log.info("Mock KYC: verifying PAN {} for user {} → VERIFIED", panNumber, userId);
        return KycResult.builder()
                .status("VERIFIED")
                .build();
    }
}
