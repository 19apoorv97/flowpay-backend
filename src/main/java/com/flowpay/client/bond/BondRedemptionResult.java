package com.flowpay.client.bond;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BondRedemptionResult {
    private BigDecimal redeemedAmount;
    private String status;
}
