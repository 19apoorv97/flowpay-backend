package com.flowpay.client.aa;

import java.util.UUID;

public interface AccountAggregatorClient {
    CardStatementDTO fetchStatement(UUID cardId);
}
