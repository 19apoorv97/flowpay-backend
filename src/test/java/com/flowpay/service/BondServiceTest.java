package com.flowpay.service;

import com.flowpay.client.bond.BondApiClient;
import com.flowpay.client.bond.BondPurchaseResult;
import com.flowpay.client.bond.BondRedemptionResult;
import com.flowpay.entity.BondInvestment;
import com.flowpay.entity.PoolAccount;
import com.flowpay.enums.BondStatus;
import com.flowpay.enums.PoolStatus;
import com.flowpay.repository.BondInvestmentRepository;
import com.flowpay.repository.PoolAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BondServiceTest {

    @Mock BondApiClient bondApiClient;
    @Mock BondInvestmentRepository bondRepository;
    @Mock PoolAccountRepository poolAccountRepository;
    @Mock NotificationService notificationService;

    @InjectMocks BondService bondService;

    private PoolAccount pool;

    @BeforeEach
    void setup() {
        pool = new PoolAccount();
        pool.setId(1L);
        pool.setTotalCorpus(new BigDecimal("500000"));
        pool.setLiquidBalance(new BigDecimal("100000"));
        pool.setInvestedBalance(new BigDecimal("400000"));
        pool.setStatus(PoolStatus.GREEN);
    }

    // -------------------------------------------------------
    // accrueDaily — 12% p.a. daily accrual
    // -------------------------------------------------------
    @Test
    void accrueDaily_updatesCurrentValueAndAccruedInterest() {
        BondInvestment bond = makeActiveBond("100000", "12.0", 30); // started 30 days ago
        when(bondRepository.findByStatus(BondStatus.ACTIVE)).thenReturn(List.of(bond));
        when(bondRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));

        bondService.accrueDaily();

        ArgumentCaptor<BondInvestment> captor = ArgumentCaptor.forClass(BondInvestment.class);
        verify(bondRepository).save(captor.capture());
        BondInvestment saved = captor.getValue();

        // After 30 days at 12% p.a. on 100,000 → accrued ≈ 985.0 (100000 * 0.12 * 30/365)
        assertThat(saved.getAccruedInterest()).isGreaterThan(BigDecimal.ZERO);
        assertThat(saved.getCurrentValue()).isGreaterThan(new BigDecimal("100000"));
    }

    @Test
    void accrueDaily_marksMaturedAndReturnsToPoolWhenPastMaturity() {
        BondInvestment bond = makeActiveBond("50000", "12.0", 400); // started 400 days ago, 12-month tenure
        bond.setMaturityDate(LocalDate.now().minusDays(5)); // already matured
        when(bondRepository.findByStatus(BondStatus.ACTIVE)).thenReturn(List.of(bond));
        when(bondRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        bondService.accrueDaily();

        ArgumentCaptor<BondInvestment> bondCaptor = ArgumentCaptor.forClass(BondInvestment.class);
        verify(bondRepository).save(bondCaptor.capture());
        assertThat(bondCaptor.getValue().getStatus()).isEqualTo(BondStatus.MATURED);

        // Pool liquid balance should increase
        ArgumentCaptor<PoolAccount> poolCaptor = ArgumentCaptor.forClass(PoolAccount.class);
        verify(poolAccountRepository).save(poolCaptor.capture());
        assertThat(poolCaptor.getValue().getLiquidBalance())
                .isGreaterThan(new BigDecimal("100000"));
    }

    // -------------------------------------------------------
    // investSurplus — only when GREEN and surplus > threshold
    // -------------------------------------------------------
    @Test
    void investSurplus_doesNotInvestWhenPoolIsNotGreen() {
        pool.setStatus(PoolStatus.YELLOW);
        when(poolAccountRepository.findSingleton()).thenReturn(Optional.of(pool));

        bondService.investSurplus();

        verify(bondApiClient, never()).purchaseBond(any(), anyInt());
    }

    @Test
    void investSurplus_doesNotInvestWhenSurplusBelowThreshold() {
        // liquidBalance=100000, corpus=500000, reservePct=20% → reserve=100000
        // surplus = liquid - reserve = 0 → below 10000 threshold
        pool.setLiquidBalance(new BigDecimal("100000"));
        pool.setTotalCorpus(new BigDecimal("500000"));
        pool.setStatus(PoolStatus.GREEN);
        when(poolAccountRepository.findSingleton()).thenReturn(Optional.of(pool));

        bondService.investSurplus();

        verify(bondApiClient, never()).purchaseBond(any(), anyInt());
    }

    @Test
    void investSurplus_purchasesBondWhenGreenAndSurplusAboveThreshold() {
        // liquid=200000, corpus=500000, reserve=20%→100000 → surplus=100000 > 10000
        pool.setLiquidBalance(new BigDecimal("200000"));
        pool.setTotalCorpus(new BigDecimal("500000"));
        pool.setStatus(PoolStatus.GREEN);
        when(poolAccountRepository.findSingleton()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bondApiClient.purchaseBond(any(), anyInt()))
                .thenReturn(BondPurchaseResult.builder()
                        .bondRef("BOND-NEW-001")
                        .rate(new BigDecimal("12.0"))
                        .startDate(LocalDate.now())
                        .maturityDate(LocalDate.now().plusMonths(12))
                        .build());
        when(bondRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        bondService.investSurplus();

        verify(bondApiClient).purchaseBond(any(), anyInt());
        verify(bondRepository).save(any());
    }

    // -------------------------------------------------------
    // redeemBond — early redemption returns funds to pool
    // -------------------------------------------------------
    @Test
    void redeemBond_returnsCurrentValueToPoolAndMarksRedeemed() {
        BondInvestment bond = makeActiveBond("80000", "12.0", 60);
        bond.setCurrentValue(new BigDecimal("81577"));
        when(bondRepository.findById(bond.getId())).thenReturn(Optional.of(bond));
        when(bondRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(bondApiClient.redeemBond(anyString()))
                .thenReturn(BondRedemptionResult.builder()
                        .redeemedAmount(new BigDecimal("81577"))
                        .status("SUCCESS")
                        .build());

        bondService.redeemBond(bond.getId());

        ArgumentCaptor<BondInvestment> bondCaptor = ArgumentCaptor.forClass(BondInvestment.class);
        verify(bondRepository).save(bondCaptor.capture());
        assertThat(bondCaptor.getValue().getStatus()).isEqualTo(BondStatus.REDEEMED_EARLY);

        ArgumentCaptor<PoolAccount> poolCaptor = ArgumentCaptor.forClass(PoolAccount.class);
        verify(poolAccountRepository).save(poolCaptor.capture());
        assertThat(poolCaptor.getValue().getLiquidBalance())
                .isEqualByComparingTo(new BigDecimal("100000").add(new BigDecimal("81577")));
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private BondInvestment makeActiveBond(String invested, String rate, int daysAgo) {
        BondInvestment b = new BondInvestment();
        b.setId(UUID.randomUUID());
        b.setBondRef("BOND-TEST-" + UUID.randomUUID().toString().substring(0, 8));
        b.setBondName("Test Bond");
        b.setIssuerName("Test Issuer");
        b.setInvestedAmount(new BigDecimal(invested));
        b.setInterestRate(new BigDecimal(rate));
        b.setTenureMonths(12);
        b.setStartDate(LocalDate.now().minusDays(daysAgo));
        b.setMaturityDate(LocalDate.now().minusDays(daysAgo).plusMonths(12));
        b.setCurrentValue(new BigDecimal(invested));
        b.setAccruedInterest(BigDecimal.ZERO);
        b.setStatus(BondStatus.ACTIVE);
        return b;
    }
}
