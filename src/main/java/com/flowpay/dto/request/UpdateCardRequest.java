package com.flowpay.dto.request;

import com.flowpay.enums.StatementFetchMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class UpdateCardRequest {
    private String bankName;
    private String cardNickname;

    @Pattern(regexp = "^\\d{4}$", message = "Must be exactly 4 digits")
    private String last4Digits;

    @Min(value = 1, message = "Billing cycle start day must be between 1 and 28")
    @Max(value = 28, message = "Billing cycle start day must be between 1 and 28")
    private Integer billingCycleStartDay;

    @Min(value = 1, message = "Due day must be between 1 and 28")
    @Max(value = 28, message = "Due day must be between 1 and 28")
    private Integer dueDayOfMonth;

    @DecimalMin(value = "0", message = "Credit limit cannot be negative")
    private BigDecimal creditLimit;

    private StatementFetchMethod statementFetchMethod;
}
