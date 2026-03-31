package com.flowpay.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ManualStatementRequest {
    @NotBlank(message = "Statement month is required (YYYY-MM)")
    private String statementMonth;

    @NotNull(message = "Total due is required")
    @DecimalMin(value = "0.01", message = "Total due must be positive")
    private BigDecimal totalDue;

    private BigDecimal minimumDue;
    private BigDecimal totalSpend;

    @NotNull(message = "Statement date is required")
    private LocalDate statementDate;

    @NotNull(message = "Due date is required")
    private LocalDate dueDate;
}
