package com.flowpay.dto.response;

import com.flowpay.enums.BondStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
public class BondResponse {
    private UUID id;
    private String bondName;
    private String issuerName;
    private String bondRef;
    private BigDecimal investedAmount;
    private BigDecimal interestRate;
    private int tenureMonths;
    private LocalDate startDate;
    private LocalDate maturityDate;
    private BigDecimal currentValue;
    private BigDecimal accruedInterest;
    private BondStatus status;
}
