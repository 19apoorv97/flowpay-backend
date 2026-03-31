package com.flowpay.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class InvestBondRequest {
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "10000", message = "Minimum investment amount is ₹10,000")
    private BigDecimal amount;
}
