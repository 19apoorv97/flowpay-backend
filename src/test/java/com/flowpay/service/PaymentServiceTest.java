package com.flowpay.service;

import com.flowpay.client.bbps.BbpsPaymentClient;
import com.flowpay.client.bbps.BillPaymentResult;
import com.flowpay.entity.*;
import com.flowpay.enums.*;
import com.flowpay.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock BbpsPaymentClient bbpsPaymentClient;
    @Mock CardStatementRepository statementRepository;
    @Mock PaymentTransactionRepository transactionRepository;
    @Mock PoolService poolService;
    @Mock BondService bondService;
    @Mock NotificationService notificationService;

    @InjectMocks PaymentService paymentService;

    private PoolAccount pool;
    private CardStatement statement;
    private User user;
    private CreditCard card;

    @BeforeEach
    void setup() {
        pool = new PoolAccount();
        pool.setId(1L);
        pool.setTotalCorpus(new BigDecimal("500000"));
        pool.setLiquidBalance(new BigDecimal("100000"));
        pool.setStatus(PoolStatus.GREEN);

        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setWalletBalance(BigDecimal.ZERO);

        card = new CreditCard();
        card.setId(UUID.randomUUID());
        card.setLast4Digits("1234");
        card.setBankName("HDFC Bank");
        card.setUser(user);

        statement = new CardStatement();
        statement.setId(UUID.randomUUID());
        statement.setCard(card);
        statement.setTotalDue(new BigDecimal("15000"));
        statement.setDueDate(LocalDate.now());
        statement.setPaymentStatus(PaymentStatus.PENDING);
        statement.setStatementMonth("2026-02");
    }

    // -------------------------------------------------------
    // payBill — success path
    // -------------------------------------------------------
    @Test
    void payBill_successfullyPaysAndUpdateStatement() {
        when(poolService.getPoolWithLock()).thenReturn(pool);
        when(bbpsPaymentClient.payBill(anyString(), anyString(), any()))
                .thenReturn(new BillPaymentResult("BBPS-REF-001", "SUCCESS"));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PaymentTransaction tx = paymentService.payBill(statement);

        assertThat(tx.getStatus()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(tx.getBankReferenceId()).isEqualTo("BBPS-REF-001");
        assertThat(statement.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(statement.isPaidFromPool()).isTrue();
    }

    @Test
    void payBill_deductsFromPoolLiquidBalance() {
        BigDecimal initialLiquid = pool.getLiquidBalance();
        when(poolService.getPoolWithLock()).thenReturn(pool);
        when(bbpsPaymentClient.payBill(anyString(), anyString(), any()))
                .thenReturn(new BillPaymentResult("BBPS-REF-002", "SUCCESS"));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        paymentService.payBill(statement);

        assertThat(pool.getLiquidBalance())
                .isEqualByComparingTo(initialLiquid.subtract(statement.getTotalDue()));
    }

    @Test
    void payBill_callsAllocateLedgerEntries() {
        when(poolService.getPoolWithLock()).thenReturn(pool);
        when(bbpsPaymentClient.payBill(anyString(), anyString(), any()))
                .thenReturn(new BillPaymentResult("BBPS-REF-003", "SUCCESS"));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        paymentService.payBill(statement);

        verify(poolService).allocateLedgerEntries(eq(user), eq(statement.getTotalDue()));
    }

    // -------------------------------------------------------
    // payBill — insufficient liquidity
    // -------------------------------------------------------
    @Test
    void payBill_marksFailedWhenPoolInsufficientAndNoBondsToRedeem() {
        pool.setLiquidBalance(new BigDecimal("5000")); // less than 15000 due
        when(poolService.getPoolWithLock()).thenReturn(pool);
        when(bondService.getBonds()).thenReturn(List.of()); // no bonds
        when(poolService.getPoolAccount()).thenReturn(pool);
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        PaymentTransaction tx = paymentService.payBill(statement);

        assertThat(tx.getStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(statement.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
        verify(notificationService).sendPaymentFailureAlert(anyString(), anyString());
    }

    // -------------------------------------------------------
    // processAllPendingPayments — FIFO ordering
    // -------------------------------------------------------
    @Test
    void processAllPendingPayments_processesEachStatementAndRecalculatesPool() {
        CardStatement s1 = makeStatement("10000");
        CardStatement s2 = makeStatement("20000");

        when(statementRepository.findPendingByDueDateLessThanEqual(anyList(), any()))
                .thenReturn(List.of(s1, s2));
        when(poolService.getPoolWithLock()).thenReturn(pool);
        when(bbpsPaymentClient.payBill(anyString(), anyString(), any()))
                .thenReturn(new BillPaymentResult("BBPS-X", "SUCCESS"));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        paymentService.processAllPendingPayments();

        verify(poolService, times(2)).allocateLedgerEntries(any(), any());
        verify(poolService).recalculateAndUpdatePool();
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private CardStatement makeStatement(String amount) {
        CardStatement s = new CardStatement();
        s.setId(UUID.randomUUID());
        s.setCard(card);
        s.setTotalDue(new BigDecimal(amount));
        s.setDueDate(LocalDate.now());
        s.setPaymentStatus(PaymentStatus.PENDING);
        s.setStatementMonth("2026-02");
        return s;
    }
}
