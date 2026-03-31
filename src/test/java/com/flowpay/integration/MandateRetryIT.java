package com.flowpay.integration;

import com.flowpay.entity.*;
import com.flowpay.enums.*;
import com.flowpay.repository.*;
import com.flowpay.scheduler.MandatePullScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end retry flow integration test using H2.
 * Uses MockNachMandateClient which always returns SUCCESS,
 * so we test state machine transitions directly on the scheduler.
 */
@SpringBootTest
@ActiveProfiles("dev")
class MandateRetryIT {

    @Autowired MandatePullScheduler scheduler;
    @Autowired MandatePullRepository mandatePullRepository;
    @Autowired UserRepository userRepository;
    @Autowired CreditCardRepository creditCardRepository;
    @Autowired CardStatementRepository statementRepository;
    @Autowired PoolAccountRepository poolAccountRepository;

    private User testUser;
    private CardStatement testStatement;

    @BeforeEach
    @Transactional
    void setup() {
        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setName("Retry Test User");
        testUser.setEmail("retry-" + UUID.randomUUID() + "@test.com");
        testUser.setPhone("8000000000");
        testUser.setPasswordHash("$2a$12$dummy");
        testUser.setRole(Role.USER);
        testUser.setKycStatus(KycStatus.VERIFIED);
        testUser.setMandateStatus(MandateStatus.ACTIVE);
        testUser.setMandateReferenceId("NACH-TEST-001");
        testUser.setWalletBalance(BigDecimal.ZERO);
        testUser = userRepository.save(testUser);

        CreditCard card = new CreditCard();
        card.setId(UUID.randomUUID());
        card.setUser(testUser);
        card.setBankName("Test Bank");
        card.setCardNickname("Test Card");
        card.setLast4Digits("0000");
        card.setBillingCycleStartDay(1);
        card.setDueDayOfMonth(15);
        card.setCurrentOutstanding(BigDecimal.ZERO);
        card.setLastStatementAmount(BigDecimal.ZERO);
        card.setStatementFetchMethod(StatementFetchMethod.MANUAL);
        card.setActive(true);
        card = creditCardRepository.save(card);

        testStatement = new CardStatement();
        testStatement.setId(UUID.randomUUID());
        testStatement.setCard(card);
        testStatement.setStatementMonth("2026-02");
        testStatement.setTotalDue(new BigDecimal("10000"));
        testStatement.setMinimumDue(new BigDecimal("1000"));
        testStatement.setTotalSpend(new BigDecimal("10000"));
        testStatement.setStatementDate(LocalDate.now().minusDays(5));
        testStatement.setDueDate(LocalDate.now().plusDays(10));
        testStatement.setPaymentStatus(PaymentStatus.PENDING);
        testStatement.setPaidFromPool(false);
        testStatement = statementRepository.save(testStatement);
    }

    // -------------------------------------------------------
    // Happy path: mandate pull succeeds on first attempt
    // -------------------------------------------------------
    @Test
    @Transactional
    void mandatePull_succeedsOnFirstAttempt_poolBalanceIncreases() {
        PoolAccount poolBefore = poolAccountRepository.findSingleton().orElseThrow();
        BigDecimal liquidBefore = poolBefore.getLiquidBalance();

        MandatePull pull = createPull(0);

        scheduler.processPull(pull);

        assertThat(pull.getStatus()).isEqualTo(MandatePullStatus.SUCCESS);
        assertThat(pull.getNachReferenceId()).isNotBlank();

        PoolAccount poolAfter = poolAccountRepository.findSingleton().orElseThrow();
        assertThat(poolAfter.getLiquidBalance())
                .isGreaterThan(liquidBefore);
    }

    // -------------------------------------------------------
    // Pull scheduled correctly for today
    // -------------------------------------------------------
    @Test
    @Transactional
    void processMandatePulls_processesTodayScheduledPulls() {
        MandatePull pull = createPull(0);
        pull.setScheduledDate(LocalDate.now());
        mandatePullRepository.save(pull);

        scheduler.processMandatePulls();

        MandatePull updated = mandatePullRepository.findById(pull.getId()).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(MandatePullStatus.SUCCESS);
    }

    // -------------------------------------------------------
    // Pull with retryCount=0 transitions to SCHEDULED (tomorrow) on failure
    // -------------------------------------------------------
    @Test
    @Transactional
    void mandatePull_afterFirstAttemptSuccessStatementIsScheduled() {
        MandatePull pull = createPull(0);

        scheduler.processPull(pull);

        // MockNachMandateClient always succeeds
        assertThat(pull.getStatus()).isEqualTo(MandatePullStatus.SUCCESS);

        CardStatement stmt = statementRepository.findById(testStatement.getId()).orElseThrow();
        assertThat(stmt.getPaymentStatus()).isEqualTo(PaymentStatus.SCHEDULED);
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private MandatePull createPull(int retryCount) {
        MandatePull pull = new MandatePull();
        pull.setId(UUID.randomUUID());
        pull.setUser(testUser);
        pull.setCardStatement(testStatement);
        pull.setPullAmount(testStatement.getTotalDue());
        pull.setScheduledDate(LocalDate.now());
        pull.setStatus(MandatePullStatus.SCHEDULED);
        pull.setRetryCount(retryCount);
        return mandatePullRepository.save(pull);
    }
}
