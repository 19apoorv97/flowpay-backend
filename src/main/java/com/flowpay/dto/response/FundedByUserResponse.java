package com.flowpay.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class FundedByUserResponse {
    private String maskedName;
    private BigDecimal contribution;
}
