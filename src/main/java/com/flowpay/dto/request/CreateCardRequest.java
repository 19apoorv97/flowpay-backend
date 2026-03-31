package com.flowpay.dto.request;

import com.flowpay.enums.StatementFetchMethod;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateCardRequest {
    @NotBlank(message = "Bank name is required")
    private String bankName;

    private String cardNickname;

    @NotBlank(message = "Last 4 digits are required")
    @Pattern(regexp = "^\\d{4}$", message = "Must be exactly 4 digits")
    private String last4Digits;

    @Min(value = 1, message = "Billing cycle start day must be between 1 and 28")
    @Max(value = 28, message = "Billing cycle start day must be between 1 and 28")
    private int billingCycleStartDay;

    @Min(value = 1, message = "Due day must be between 1 and 28")
    @Max(value = 28, message = "Due day must be between 1 and 28")
    private int dueDayOfMonth;

    @DecimalMin(value = "0", message = "Credit limit cannot be negative")
    private BigDecimal creditLimit;

    private StatementFetchMethod statementFetchMethod = StatementFetchMethod.MANUAL;
}
