package com.flowpay.client.bond;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Primary
@Slf4j
public class MockBondApiClient implements BondApiClient {

    private static final BigDecimal ANNUAL_RATE = BigDecimal.valueOf(12.0);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal DAYS_IN_YEAR = BigDecimal.valueOf(365);

    private final ConcurrentHashMap<String, BondEntry> bonds = new ConcurrentHashMap<>();

    private static class BondEntry {
        final BigDecimal amount;
        final LocalDate startDate;
        final BigDecimal rate;

        BondEntry(BigDecimal amount, LocalDate startDate, BigDecimal rate) {
            this.amount = amount;
            this.startDate = startDate;
            this.rate = rate;
        }
    }

    @Override
    public BondPurchaseResult purchaseBond(BigDecimal amount, int tenureMonths) {
        String bondRef = "BOND-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        LocalDate startDate = LocalDate.now();
        LocalDate maturityDate = startDate.plusMonths(tenureMonths);

        bonds.put(bondRef, new BondEntry(amount, startDate, ANNUAL_RATE));

        log.info("Mock Bond: purchased ₹{} bond → ref={}, matures={}", amount, bondRef, maturityDate);
        return BondPurchaseResult.builder()
                .bondRef(bondRef)
                .rate(ANNUAL_RATE)
                .startDate(startDate)
                .maturityDate(maturityDate)
                .build();
    }

    @Override
    public BigDecimal getCurrentValue(String bondRef) {
        BondEntry entry = bonds.get(bondRef);
        if (entry == null) {
            return BigDecimal.ZERO;
        }
        long daysSinceStart = ChronoUnit.DAYS.between(entry.startDate, LocalDate.now());
        BigDecimal accruedInterest = entry.amount
                .multiply(entry.rate)
                .divide(HUNDRED, 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(daysSinceStart))
                .divide(DAYS_IN_YEAR, 4, RoundingMode.HALF_UP);
        return entry.amount.add(accruedInterest);
    }

    @Override
    public BondRedemptionResult redeemBond(String bondRef) {
        BondEntry entry = bonds.remove(bondRef);
        if (entry == null) {
            return BondRedemptionResult.builder()
                    .redeemedAmount(BigDecimal.ZERO)
                    .status("NOT_FOUND")
                    .build();
        }
        BigDecimal currentValue = getCurrentValueInternal(entry);
        log.info("Mock Bond: redeemed {} → ₹{}", bondRef, currentValue);
        return BondRedemptionResult.builder()
                .redeemedAmount(currentValue)
                .status("SUCCESS")
                .build();
    }

    private BigDecimal getCurrentValueInternal(BondEntry entry) {
        long daysSinceStart = ChronoUnit.DAYS.between(entry.startDate, LocalDate.now());
        BigDecimal accruedInterest = entry.amount
                .multiply(entry.rate)
                .divide(HUNDRED, 10, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(daysSinceStart))
                .divide(DAYS_IN_YEAR, 4, RoundingMode.HALF_UP);
        return entry.amount.add(accruedInterest);
    }
}
