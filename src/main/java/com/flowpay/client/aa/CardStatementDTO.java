package com.flowpay.client.aa;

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
public class CardStatementDTO {
    private String statementMonth;
    private BigDecimal totalDue;
    private BigDecimal minimumDue;
    private BigDecimal totalSpend;
    private LocalDate statementDate;
    private LocalDate dueDate;
}
