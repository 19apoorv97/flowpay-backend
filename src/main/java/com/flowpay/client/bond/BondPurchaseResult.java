package com.flowpay.client.bond;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BondPurchaseResult {
    private String bondRef;
    private BigDecimal rate;
    private LocalDate startDate;
    private LocalDate maturityDate;
}
