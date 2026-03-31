package com.flowpay.client.bond;

import java.math.BigDecimal;

public interface BondApiClient {
    BondPurchaseResult purchaseBond(BigDecimal amount, int tenureMonths);
    BigDecimal getCurrentValue(String bondRef);
    BondRedemptionResult redeemBond(String bondRef);
}
