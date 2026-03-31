package com.flowpay.integration;

import com.flowpay.entity.PoolAccount;
import com.flowpay.enums.PoolStatus;
import com.flowpay.repository.PoolAccountRepository;
import com.flowpay.service.PoolService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests pool status transitions with real DB state (H2).
 */
@SpringBootTest
@ActiveProfiles("dev")
class LiquidityThresholdIT {

    @Autowired PoolService poolService;
    @Autowired PoolAccountRepository poolAccountRepository;

    // -------------------------------------------------------
    // GREEN → YELLOW transition
    // -------------------------------------------------------
    @Test
    @Transactional
    void pool_transitionsFromGreenToYellowWhenLiquidityDrops() {
        // Reduce liquid balance to 8% (within YELLOW 5-15% band)
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setLiquidBalance(new BigDecimal("40000")); // 8% of 500000
        pool.setTotalCorpus(new BigDecimal("500000"));
        poolAccountRepository.save(pool);

        poolService.recalculateAndUpdatePool();

        PoolAccount updated = poolAccountRepository.findSingleton().orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(PoolStatus.YELLOW);
        assertThat(updated.getLiquidityRatio())
                .isGreaterThan(new BigDecimal("5"))
                .isLessThan(new BigDecimal("15"));
    }

    // -------------------------------------------------------
    // YELLOW → RED transition
    // -------------------------------------------------------
    @Test
    @Transactional
    void pool_transitionsFromYellowToRedWhenLiquidityDropsBelow5() {
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setLiquidBalance(new BigDecimal("10000")); // 2% of 500000
        pool.setTotalCorpus(new BigDecimal("500000"));
        poolAccountRepository.save(pool);

        poolService.recalculateAndUpdatePool();

        PoolAccount updated = poolAccountRepository.findSingleton().orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(PoolStatus.RED);
        assertThat(updated.getLiquidityRatio()).isLessThan(new BigDecimal("5"));
    }

    // -------------------------------------------------------
    // RED → GREEN recovery
    // -------------------------------------------------------
    @Test
    @Transactional
    void pool_recoversToGreenAfterLiquidityRestored() {
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setLiquidBalance(new BigDecimal("10000"));
        pool.setTotalCorpus(new BigDecimal("500000"));
        pool.setStatus(PoolStatus.RED);
        poolAccountRepository.save(pool);

        // Restore liquidity
        pool.setLiquidBalance(new BigDecimal("150000")); // 30%
        poolAccountRepository.save(pool);

        poolService.recalculateAndUpdatePool();

        PoolAccount updated = poolAccountRepository.findSingleton().orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(PoolStatus.GREEN);
    }

    // -------------------------------------------------------
    // Ratio is correctly calculated
    // -------------------------------------------------------
    @Test
    @Transactional
    void recalculate_setsCorrectLiquidityRatio() {
        PoolAccount pool = poolAccountRepository.findByIdWithLock().orElseThrow();
        pool.setLiquidBalance(new BigDecimal("75000"));
        pool.setTotalCorpus(new BigDecimal("500000")); // 15%
        poolAccountRepository.save(pool);

        poolService.recalculateAndUpdatePool();

        PoolAccount updated = poolAccountRepository.findSingleton().orElseThrow();
        // 75000/500000*100 = 15.00
        assertThat(updated.getLiquidityRatio())
                .isEqualByComparingTo(new BigDecimal("15.00"));
    }
}
