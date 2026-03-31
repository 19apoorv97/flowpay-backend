package com.flowpay.exception;

import java.math.BigDecimal;

public class InsufficientPoolLiquidityException extends RuntimeException {
    public InsufficientPoolLiquidityException(String message) {
        super(message);
    }

    public InsufficientPoolLiquidityException(BigDecimal required, BigDecimal available) {
        super("Insufficient pool liquidity. Required: " + required + ", Available: " + available);
    }
}
