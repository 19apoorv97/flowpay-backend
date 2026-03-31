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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PoolServiceTest {

    @Mock PoolAccountRepository poolAccountRepository;
    @Mock PoolLedgerRepository poolLedgerRepository;
    @Mock PoolLiquidityLogRepository poolLiquidityLogRepository;
    @Mock CardStatementRepository cardStatementRepository;
    @Mock NotificationService notificationService;

    @InjectMocks PoolService poolService;

    private PoolAccount pool;
    private User user;
    private CardStatement statement;

    @BeforeEach
    void setup() {
        pool = new PoolAccount();
        pool.setId(1L);
        pool.setTotalCorpus(new BigDecimal("500000"));
        pool.setLiquidBalance(new BigDecimal("100000"));
        pool.setInvestedBalance(new BigDecimal("400000"));
        pool.setLiquidityRatio(new BigDecimal("20.00"));
        pool.setStatus(PoolStatus.GREEN);

        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("test@example.com");
        user.setMandateStatus(MandateStatus.ACTIVE);

        statement = new CardStatement();
        statement.setId(UUID.randomUUID());
        statement.setTotalDue(new BigDecimal("10000"));
        statement.setPaymentStatus(PaymentStatus.PENDING);
        statement.setDueDate(LocalDate.now());
    }

    // -------------------------------------------------------
    // addToPool
    // -------------------------------------------------------
    @Test
    void addToPool_increasesLiquidBalanceAndCorpus() {
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        poolService.addToPool(user, statement, new BigDecimal("15000"));

        ArgumentCaptor<PoolAccount> poolCaptor = ArgumentCaptor.forClass(PoolAccount.class);
        verify(poolAccountRepository).save(poolCaptor.capture());
        PoolAccount saved = poolCaptor.getValue();
        assertThat(saved.getLiquidBalance()).isEqualByComparingTo("115000");
        assertThat(saved.getTotalCorpus()).isEqualByComparingTo("515000");
    }

    @Test
    void addToPool_createsDepositedLedgerEntry() {
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        poolService.addToPool(user, statement, new BigDecimal("10000"));

        ArgumentCaptor<PoolLedger> ledgerCaptor = ArgumentCaptor.forClass(PoolLedger.class);
        verify(poolLedgerRepository).save(ledgerCaptor.capture());
        PoolLedger ledger = ledgerCaptor.getValue();
        assertThat(ledger.getStatus()).isEqualTo(PoolLedgerStatus.DEPOSITED);
        assertThat(ledger.getDepositAmount()).isEqualByComparingTo("10000");
        assertThat(ledger.isUsedForPayment()).isFalse();
    }

    // -------------------------------------------------------
    // allocateLedgerEntries — FIFO ordering
    // -------------------------------------------------------
    @Test
    void allocateLedgerEntries_allocatesOldestFirst() {
        PoolLedger old = makeLedger("5000");
        PoolLedger recent = makeLedger("8000");

        when(poolLedgerRepository.findByStatusOrderByDepositedAtAsc(PoolLedgerStatus.DEPOSITED))
                .thenReturn(List.of(old, recent));
        when(poolLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        poolService.allocateLedgerEntries(user, new BigDecimal("5000"));

        assertThat(old.getStatus()).isEqualTo(PoolLedgerStatus.ALLOCATED);
        assertThat(recent.getStatus()).isEqualTo(PoolLedgerStatus.DEPOSITED); // untouched
    }

    @Test
    void allocateLedgerEntries_consumesMultipleEntriesForLargeAmount() {
        PoolLedger entry1 = makeLedger("3000");
        PoolLedger entry2 = makeLedger("3000");
        PoolLedger entry3 = makeLedger("5000");

        when(poolLedgerRepository.findByStatusOrderByDepositedAtAsc(PoolLedgerStatus.DEPOSITED))
                .thenReturn(List.of(entry1, entry2, entry3));
        when(poolLedgerRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Need ₹6,000 → consumes entry1 fully, entry2 fully, leaves entry3
        poolService.allocateLedgerEntries(user, new BigDecimal("6000"));

        assertThat(entry1.getStatus()).isEqualTo(PoolLedgerStatus.ALLOCATED);
        assertThat(entry2.getStatus()).isEqualTo(PoolLedgerStatus.ALLOCATED);
        assertThat(entry3.getStatus()).isEqualTo(PoolLedgerStatus.DEPOSITED);
    }

    // -------------------------------------------------------
    // recalculateAndUpdatePool — liquidity ratio & status
    // -------------------------------------------------------
    @Test
    void recalculatePool_setsGreenWhenRatioAbove15() {
        pool.setLiquidBalance(new BigDecimal("100000"));
        pool.setTotalCorpus(new BigDecimal("500000")); // 20%
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolLiquidityLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        poolService.recalculateAndUpdatePool();

        verify(poolAccountRepository).save(argThat(p -> p.getStatus() == PoolStatus.GREEN));
    }

    @Test
    void recalculatePool_setsYellowWhenRatioBetween5And15() {
        pool.setLiquidBalance(new BigDecimal("40000"));
        pool.setTotalCorpus(new BigDecimal("500000")); // 8%
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolLiquidityLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        poolService.recalculateAndUpdatePool();

        verify(poolAccountRepository).save(argThat(p -> p.getStatus() == PoolStatus.YELLOW));
    }

    @Test
    void recalculatePool_setsRedAndAlertsAdminWhenRatioBelow5() {
        pool.setLiquidBalance(new BigDecimal("10000"));
        pool.setTotalCorpus(new BigDecimal("500000")); // 2%
        when(poolAccountRepository.findByIdWithLock()).thenReturn(Optional.of(pool));
        when(poolAccountRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(poolLiquidityLogRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        poolService.recalculateAndUpdatePool();

        verify(poolAccountRepository).save(argThat(p -> p.getStatus() == PoolStatus.RED));
        verify(notificationService).sendAdminAlertEmail(anyString(), anyString());
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private PoolLedger makeLedger(String amount) {
        PoolLedger l = new PoolLedger();
        l.setId(UUID.randomUUID());
        l.setDepositAmount(new BigDecimal(amount));
        l.setStatus(PoolLedgerStatus.DEPOSITED);
        return l;
    }
}
