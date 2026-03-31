package com.flowpay.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateBondRequest {
    @NotBlank(message = "Bond name is required")
    private String bondName;

    @NotBlank(message = "Issuer name is required")
    private String issuerName;

    @NotNull(message = "Invested amount is required")
    @DecimalMin(value = "10000", message = "Minimum investment is ₹10,000")
    private BigDecimal investedAmount;

    @NotNull(message = "Interest rate is required")
    @DecimalMin(value = "0.01", message = "Interest rate must be positive")
    private BigDecimal interestRate;

    @Min(value = 1, message = "Tenure must be at least 1 month")
    @Max(value = 120, message = "Tenure cannot exceed 120 months")
    private int tenureMonths = 12;
}
