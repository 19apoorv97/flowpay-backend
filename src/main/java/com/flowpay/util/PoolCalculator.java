package com.flowpay.util;

import com.flowpay.enums.PoolStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PoolCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int SCALE = 4;

    private PoolCalculator() {}

    public static BigDecimal calculateLiquidityRatio(BigDecimal liquidBalance, BigDecimal totalCorpus) {
        if (totalCorpus == null || totalCorpus.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return liquidBalance
                .multiply(HUNDRED)
                .divide(totalCorpus, SCALE, RoundingMode.HALF_UP);
    }

    public static PoolStatus determinePoolStatus(BigDecimal ratio, double greenThreshold, double redThreshold) {
        double ratioDouble = ratio.doubleValue();
        if (ratioDouble > greenThreshold) {
            return PoolStatus.GREEN;
        } else if (ratioDouble >= redThreshold) {
            return PoolStatus.YELLOW;
        } else {
            return PoolStatus.RED;
        }
    }

    public static BigDecimal calculateUserShare(BigDecimal userAvgContribution, BigDecimal totalAvgCorpus) {
        if (totalAvgCorpus == null || totalAvgCorpus.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return userAvgContribution.divide(totalAvgCorpus, SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateNetCashback(BigDecimal grossReturn, double userSharePercent) {
        return grossReturn
                .multiply(BigDecimal.valueOf(userSharePercent))
                .divide(HUNDRED, SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculatePlatformFee(BigDecimal grossReturn, double platformSharePercent) {
        return grossReturn
                .multiply(BigDecimal.valueOf(platformSharePercent))
                .divide(HUNDRED, SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateSurplusToInvest(BigDecimal liquidBalance, BigDecimal totalCorpus, double reservePercent) {
        BigDecimal minReserve = totalCorpus
                .multiply(BigDecimal.valueOf(reservePercent))
                .divide(HUNDRED, SCALE, RoundingMode.HALF_UP);
        return liquidBalance.subtract(minReserve);
    }

    public static BigDecimal calculateDailyAccrual(BigDecimal investedAmount, BigDecimal annualRatePercent) {
        return investedAmount
                .multiply(annualRatePercent)
                .divide(HUNDRED, 10, RoundingMode.HALF_UP)
                .divide(BigDecimal.valueOf(365), SCALE, RoundingMode.HALF_UP);
    }
}
