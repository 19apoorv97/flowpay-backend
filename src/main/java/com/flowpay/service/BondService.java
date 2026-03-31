package com.flowpay.service;

import com.flowpay.client.bond.BondApiClient;
import com.flowpay.client.bond.BondPurchaseResult;
import com.flowpay.client.bond.BondRedemptionResult;
import com.flowpay.config.AppProperties;
import com.flowpay.dto.response.BondResponse;
import com.flowpay.dto.response.BondSummaryResponse;
import com.flowpay.entity.BondInvestment;
import com.flowpay.entity.PoolAccount;
import com.flowpay.enums.BondStatus;
import com.flowpay.enums.PoolStatus;
import com.flowpay.exception.ResourceNotFoundException;
import com.flowpay.mapper.BondMapper;
import com.flowpay.repository.BondInvestmentRepository;
import com.flowpay.repository.PoolAccountRepository;
import com.flowpay.util.PoolCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class BondService {

    private final BondInvestmentRepository bondRepository;
    private final PoolAccountRepository poolAccountRepository;
    private final BondApiClient bondApiClient;
    private final BondMapper bondMapper;
    private final AppProperties appProperties;

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public BondInvestment purchaseBond(BigDecimal amount) {
        BondPurchaseResult result = bondApiClient.purchaseBond(amount,
                appProperties.getBond().getDefaultTenureMonths());

        BondInvestment bond = BondInvestment.builder()
                .bondName("FlowPay Bond " + result.getBondRef())
                .issuerName("FlowPay Investments Ltd")
                .bondRef(result.getBondRef())
                .investedAmount(amount)
                .interestRate(result.getRate())
                .tenureMonths(appProperties.getBond().getDefaultTenureMonths())
                .startDate(result.getStartDate())
                .maturityDate(result.getMaturityDate())
                .currentValue(amount)
                .accruedInterest(BigDecimal.ZERO)
                .status(BondStatus.ACTIVE)
                .build();

        bond = bondRepository.save(bond);

        PoolAccount pool = getPool();
        pool.setLiquidBalance(pool.getLiquidBalance().subtract(amount));
        pool.setInvestedBalance(pool.getInvestedBalance().add(amount));
        pool.setLastUpdatedAt(LocalDateTime.now());
        poolAccountRepository.save(pool);

        log.info("Purchased bond {} for ₹{}, matures {}", result.getBondRef(), amount, result.getMaturityDate());
        return bond;
    }

    @Transactional
    public Optional<BondInvestment> investSurplus() {
        PoolAccount pool = getPool();
        if (pool.getStatus() != PoolStatus.GREEN) {
            log.info("Bond investment skipped — pool status is {}", pool.getStatus());
            return Optional.empty();
        }

        BigDecimal surplus = PoolCalculator.calculateSurplusToInvest(
                pool.getLiquidBalance(),
                pool.getTotalCorpus(),
                appProperties.getPool().getMinimumLiquidReservePercent());

        if (surplus.compareTo(BigDecimal.valueOf(appProperties.getPool().getMinimumBondInvestment())) < 0) {
            log.info("Bond investment skipped — surplus ₹{} below minimum threshold", surplus);
            return Optional.empty();
        }

        return Optional.of(purchaseBond(surplus));
    }

    @Transactional
    public void accrueDaily() {
        List<BondInvestment> activeBonds = bondRepository.findByStatus(BondStatus.ACTIVE);
        PoolAccount pool = getPool();
        BigDecimal totalInvestedValue = BigDecimal.ZERO;

        for (BondInvestment bond : activeBonds) {
            BigDecimal dailyAccrual = PoolCalculator.calculateDailyAccrual(
                    bond.getInvestedAmount(), bond.getInterestRate());
            bond.setAccruedInterest(bond.getAccruedInterest().add(dailyAccrual));
            bond.setCurrentValue(bond.getInvestedAmount().add(bond.getAccruedInterest()));

            if (!LocalDate.now().isBefore(bond.getMaturityDate())) {
                bond.setStatus(BondStatus.MATURED);
                pool.setLiquidBalance(pool.getLiquidBalance().add(bond.getCurrentValue()));
                pool.setInvestedBalance(pool.getInvestedBalance().subtract(bond.getInvestedAmount()));
                log.info("Bond {} matured — returned ₹{} to pool", bond.getBondRef(), bond.getCurrentValue());
            } else {
                totalInvestedValue = totalInvestedValue.add(bond.getCurrentValue());
            }

            bondRepository.save(bond);
        }

        pool.setInvestedBalance(totalInvestedValue);
        pool.setLastUpdatedAt(LocalDateTime.now());
        poolAccountRepository.save(pool);
        log.info("Daily bond accrual complete — {} active bonds processed", activeBonds.size());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public void redeemBond(UUID bondId) {
        BondInvestment bond = bondRepository.findById(bondId)
                .orElseThrow(() -> new ResourceNotFoundException("BondInvestment", "id", bondId));

        BondRedemptionResult result = bondApiClient.redeemBond(bond.getBondRef());

        bond.setStatus(BondStatus.REDEEMED_EARLY);
        bondRepository.save(bond);

        PoolAccount pool = getPool();
        pool.setLiquidBalance(pool.getLiquidBalance().add(result.getRedeemedAmount()));
        pool.setInvestedBalance(pool.getInvestedBalance().subtract(bond.getInvestedAmount()));
        pool.setLastUpdatedAt(LocalDateTime.now());
        poolAccountRepository.save(pool);

        log.info("Bond {} redeemed early — ₹{} returned to pool", bond.getBondRef(), result.getRedeemedAmount());
    }

    @Transactional(readOnly = true)
    public List<BondResponse> getBonds() {
        return bondRepository.findAll().stream()
                .map(bondMapper::toBondResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BondResponse getBond(UUID bondId) {
        return bondMapper.toBondResponse(
                bondRepository.findById(bondId)
                        .orElseThrow(() -> new ResourceNotFoundException("BondInvestment", "id", bondId)));
    }

    @Transactional(readOnly = true)
    public BondSummaryResponse getBondSummary() {
        List<BondInvestment> allBonds = bondRepository.findAll();

        BigDecimal totalInvested = allBonds.stream()
                .filter(b -> b.getStatus() == BondStatus.ACTIVE)
                .map(BondInvestment::getInvestedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCurrentValue = allBonds.stream()
                .filter(b -> b.getStatus() == BondStatus.ACTIVE)
                .map(BondInvestment::getCurrentValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalAccrued = allBonds.stream()
                .filter(b -> b.getStatus() == BondStatus.ACTIVE)
                .map(BondInvestment::getAccruedInterest)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return BondSummaryResponse.builder()
                .totalInvested(totalInvested)
                .totalCurrentValue(totalCurrentValue)
                .totalAccruedInterest(totalAccrued)
                .activeBonds(bondRepository.countByStatus(BondStatus.ACTIVE))
                .maturedBonds(bondRepository.countByStatus(BondStatus.MATURED))
                .build();
    }

    private PoolAccount getPool() {
        return poolAccountRepository.findByIdWithLock()
                .orElseThrow(() -> new ResourceNotFoundException("PoolAccount", "id", 1L));
    }
}
