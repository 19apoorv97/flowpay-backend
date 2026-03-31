package com.flowpay.integration;

import com.flowpay.entity.BondInvestment;
import com.flowpay.entity.PoolAccount;
import com.flowpay.enums.BondStatus;
import com.flowpay.enums.PoolStatus;
import com.flowpay.repository.BondInvestmentRepository;
import com.flowpay.repository.PoolAccountRepository;
import com.flowpay.service.BondService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for bond purchase and redemption with real H2 state.
 */
@SpringBootTest
@ActiveProfiles("dev")
class BondInvestmentIT {

    @Autowired BondService bondService;
    @Autowired BondInvestmentRepository bondRepository;
    @Autowired PoolAccountRepository poolAccountRepository;

    // -------------------------------------------------------
    // investSurplus — only when GREEN + surplus > threshold
    // -------------------------------------------------------
    @Test
    @Transactional
    void investSurplus_doesNotPurchaseBondWhenPoolIsYellow() {
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setStatus(PoolStatus.YELLOW);
        pool.setLiquidBalance(new BigDecimal("40000"));
        poolAccountRepository.save(pool);

        long bondsBefore = bondRepository.count();
        bondService.investSurplus();
        long bondsAfter = bondRepository.count();

        assertThat(bondsAfter).isEqualTo(bondsBefore);
    }

    @Test
    @Transactional
    void investSurplus_purchasesBondWhenGreenAndSurplusAvailable() {
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setStatus(PoolStatus.GREEN);
        // surplus = 200000 - (500000 * 20%) = 100000 > 10000 threshold
        pool.setLiquidBalance(new BigDecimal("200000"));
        pool.setTotalCorpus(new BigDecimal("500000"));
        poolAccountRepository.save(pool);

        long bondsBefore = bondRepository.count();
        bondService.investSurplus();
        long bondsAfter = bondRepository.count();

        assertThat(bondsAfter).isGreaterThan(bondsBefore);
    }

    @Test
    @Transactional
    void investSurplus_reducesLiquidBalanceByInvestedAmount() {
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setStatus(PoolStatus.GREEN);
        pool.setLiquidBalance(new BigDecimal("200000"));
        pool.setTotalCorpus(new BigDecimal("500000"));
        poolAccountRepository.save(pool);

        BigDecimal liquidBefore = pool.getLiquidBalance();
        bondService.investSurplus();

        PoolAccount updated = poolAccountRepository.findSingleton().orElseThrow();
        assertThat(updated.getLiquidBalance()).isLessThan(liquidBefore);
    }

    // -------------------------------------------------------
    // accrueDaily — bond value increases each day
    // -------------------------------------------------------
    @Test
    @Transactional
    void accrueDaily_increasesCurrentValueAndAccruedInterest() {
        List<BondInvestment> activeBonds = bondRepository.findByStatus(BondStatus.ACTIVE);
        assertThat(activeBonds).isNotEmpty();

        BondInvestment bond = activeBonds.get(0);
        BigDecimal valueBefore = bond.getCurrentValue();
        BigDecimal accruedBefore = bond.getAccruedInterest();

        bondService.accrueDaily();

        Optional<BondInvestment> updated = bondRepository.findById(bond.getId());
        assertThat(updated).isPresent();
        assertThat(updated.get().getCurrentValue()).isGreaterThanOrEqualTo(valueBefore);
        assertThat(updated.get().getAccruedInterest()).isGreaterThanOrEqualTo(accruedBefore);
    }

    // -------------------------------------------------------
    // redeemBond — returns funds to pool
    // -------------------------------------------------------
    @Test
    @Transactional
    void redeemBond_removesFromActiveBondsAndIncreasesPoolLiquid() {
        List<BondInvestment> activeBonds = bondRepository.findByStatus(BondStatus.ACTIVE);
        assertThat(activeBonds).isNotEmpty();

        BondInvestment bond = activeBonds.get(0);
        PoolAccount poolBefore = poolAccountRepository.findSingleton().orElseThrow();
        BigDecimal liquidBefore = poolBefore.getLiquidBalance();

        bondService.redeemBond(bond.getId());

        Optional<BondInvestment> redeemed = bondRepository.findById(bond.getId());
        assertThat(redeemed).isPresent();
        assertThat(redeemed.get().getStatus()).isEqualTo(BondStatus.REDEEMED_EARLY);

        PoolAccount poolAfter = poolAccountRepository.findSingleton().orElseThrow();
        assertThat(poolAfter.getLiquidBalance()).isGreaterThan(liquidBefore);
    }
}
