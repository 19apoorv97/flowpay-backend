package com.flowpay.service;

import com.flowpay.entity.*;
import com.flowpay.enums.*;
import com.flowpay.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CashbackServiceTest {

    @Mock UserRepository userRepository;
    @Mock PoolLedgerRepository poolLedgerRepository;
    @Mock BondInvestmentRepository bondInvestmentRepository;
    @Mock CashbackLedgerRepository cashbackLedgerRepository;
    @Mock NotificationService notificationService;

    @InjectMocks CashbackService cashbackService;

    private User userA;
    private User userB;

    @BeforeEach
    void setup() {
        userA = new User();
        userA.setId(UUID.randomUUID());
        userA.setEmail("a@example.com");
        userA.setMandateStatus(MandateStatus.ACTIVE);
        userA.setWalletBalance(BigDecimal.ZERO);

        userB = new User();
        userB.setId(UUID.randomUUID());
        userB.setEmail("b@example.com");
        userB.setMandateStatus(MandateStatus.ACTIVE);
        userB.setWalletBalance(BigDecimal.ZERO);
    }

    // -------------------------------------------------------
    // 60 / 40 split
    // -------------------------------------------------------
    @Test
    void calculateMonthlyCashback_splitsReturnsSixtyFortyBetweenUserAndPlatform() {
        // userA contributed 30,000 avg; userB contributed 20,000 avg → total 50,000
        // totalBondReturn = 5,000  → userA share = 3,000 gross → 1,800 net (60%)
        BondInvestment bond = makeBond("400000", new BigDecimal("12.0"));
        PoolLedger entryA = makeLedger(userA, "30000");
        PoolLedger entryB = makeLedger(userB, "20000");

        when(userRepository.findAllByMandateStatus(MandateStatus.ACTIVE))
                .thenReturn(List.of(userA, userB));
        when(bondInvestmentRepository.findByStatus(BondStatus.ACTIVE))
                .thenReturn(List.of(bond));
        when(poolLedgerRepository.findByUserAndDepositedAtBetween(eq(userA), any(), any()))
                .thenReturn(List.of(entryA));
        when(poolLedgerRepository.findByUserAndDepositedAtBetween(eq(userB), any(), any()))
                .thenReturn(List.of(entryB));
        when(cashbackLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        cashbackService.calculateMonthlyCashback();

        ArgumentCaptor<CashbackLedger> captor = ArgumentCaptor.forClass(CashbackLedger.class);
        verify(cashbackLedgerRepository, times(2)).save(captor.capture());

        List<CashbackLedger> saved = captor.getAllValues();
        CashbackLedger ledgerA = saved.stream()
                .filter(l -> l.getUser().equals(userA)).findFirst().orElseThrow();
        CashbackLedger ledgerB = saved.stream()
                .filter(l -> l.getUser().equals(userB)).findFirst().orElseThrow();

        // Net cashback = 60% of gross
        BigDecimal netA = ledgerA.getNetCashback();
        BigDecimal grossA = ledgerA.getGrossBondReturnShare();
        BigDecimal platformFeeA = ledgerA.getPlatformFeeDeducted();

        assertThat(netA).isEqualByComparingTo(grossA.multiply(new BigDecimal("0.60")).setScale(4, java.math.RoundingMode.HALF_UP));
        assertThat(platformFeeA).isEqualByComparingTo(grossA.multiply(new BigDecimal("0.40")).setScale(4, java.math.RoundingMode.HALF_UP));

        // userA gets proportionally more than userB (30k vs 20k contribution)
        assertThat(ledgerA.getNetCashback()).isGreaterThan(ledgerB.getNetCashback());
    }

    // -------------------------------------------------------
    // Proportional distribution
    // -------------------------------------------------------
    @Test
    void calculateMonthlyCashback_distributesBondReturnsProportionally() {
        // Equal contributions → equal cashback
        PoolLedger entryA = makeLedger(userA, "25000");
        BondInvestment bond = makeBond("400000", new BigDecimal("12.0"));

        when(userRepository.findAllByMandateStatus(MandateStatus.ACTIVE))
                .thenReturn(List.of(userA, userB));
        when(bondInvestmentRepository.findByStatus(BondStatus.ACTIVE))
                .thenReturn(List.of(bond));
        when(poolLedgerRepository.findByUserAndDepositedAtBetween(any(), any(), any()))
                .thenReturn(List.of(entryA)); // same amount for both
        when(cashbackLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        cashbackService.calculateMonthlyCashback();

        ArgumentCaptor<CashbackLedger> captor = ArgumentCaptor.forClass(CashbackLedger.class);
        verify(cashbackLedgerRepository, times(2)).save(captor.capture());

        List<CashbackLedger> saved = captor.getAllValues();
        assertThat(saved.get(0).getNetCashback())
                .isEqualByComparingTo(saved.get(1).getNetCashback());
    }

    // -------------------------------------------------------
    // Wallet credit
    // -------------------------------------------------------
    @Test
    void calculateMonthlyCashback_creditsWalletBalance() {
        PoolLedger entryA = makeLedger(userA, "50000");
        BondInvestment bond = makeBond("400000", new BigDecimal("12.0"));

        when(userRepository.findAllByMandateStatus(MandateStatus.ACTIVE))
                .thenReturn(List.of(userA));
        when(bondInvestmentRepository.findByStatus(BondStatus.ACTIVE))
                .thenReturn(List.of(bond));
        when(poolLedgerRepository.findByUserAndDepositedAtBetween(any(), any(), any()))
                .thenReturn(List.of(entryA));
        when(cashbackLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        cashbackService.calculateMonthlyCashback();

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getWalletBalance()).isGreaterThan(BigDecimal.ZERO);
    }

    // -------------------------------------------------------
    // Zero contribution — skip user
    // -------------------------------------------------------
    @Test
    void calculateMonthlyCashback_skipsUserWithZeroContribution() {
        BondInvestment bond = makeBond("400000", new BigDecimal("12.0"));

        when(userRepository.findAllByMandateStatus(MandateStatus.ACTIVE))
                .thenReturn(List.of(userA));
        when(bondInvestmentRepository.findByStatus(BondStatus.ACTIVE))
                .thenReturn(List.of(bond));
        when(poolLedgerRepository.findByUserAndDepositedAtBetween(any(), any(), any()))
                .thenReturn(List.of()); // no deposits

        cashbackService.calculateMonthlyCashback();

        verify(cashbackLedgerRepository, never()).save(any());
        verify(userRepository, never()).save(any());
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private BondInvestment makeBond(String invested, BigDecimal rate) {
        BondInvestment b = new BondInvestment();
        b.setId(UUID.randomUUID());
        b.setInvestedAmount(new BigDecimal(invested));
        b.setInterestRate(rate);
        b.setCurrentValue(new BigDecimal(invested));
        b.setAccruedInterest(new BigDecimal("5000")); // mock 1 month accrual
        b.setStatus(BondStatus.ACTIVE);
        b.setStartDate(java.time.LocalDate.now().minusMonths(1));
        b.setMaturityDate(java.time.LocalDate.now().plusMonths(11));
        return b;
    }

    private PoolLedger makeLedger(User user, String amount) {
        PoolLedger l = new PoolLedger();
        l.setId(UUID.randomUUID());
        l.setUser(user);
        l.setDepositAmount(new BigDecimal(amount));
        l.setStatus(PoolLedgerStatus.ALLOCATED);
        l.setDepositedAt(LocalDateTime.now().minusDays(15));
        return l;
    }
}
