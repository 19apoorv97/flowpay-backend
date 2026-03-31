package com.flowpay.client.kyc;

import java.util.UUID;

public interface KycClient {
    KycResult verifyKyc(UUID userId, String panNumber);
}
