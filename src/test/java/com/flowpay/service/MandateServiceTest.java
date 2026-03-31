package com.flowpay.service;

import com.flowpay.client.nach.MandatePullResult;
import com.flowpay.client.nach.MandateSetupResult;
import com.flowpay.client.nach.NachMandateClient;
import com.flowpay.dto.request.MandateSetupRequest;
import com.flowpay.entity.CardStatement;
import com.flowpay.entity.MandatePull;
import com.flowpay.entity.User;
import com.flowpay.enums.MandatePullStatus;
import com.flowpay.enums.MandateStatus;
import com.flowpay.repository.CardStatementRepository;
import com.flowpay.repository.MandatePullRepository;
import com.flowpay.repository.UserRepository;
import com.flowpay.scheduler.MandatePullScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MandateServiceTest {

    // --- MandateService dependencies ---
    @Mock UserRepository userRepository;
    @Mock NachMandateClient nachMandateClientForService;
    @Mock UserService userService;

    // --- MandatePullScheduler dependencies ---
    @Mock NachMandateClient nachMandateClient;
    @Mock MandatePullRepository mandatePullRepository;
    @Mock CardStatementRepository statementRepository;
    @Mock PoolService poolService;
    @Mock NotificationService notificationService;

    MandateService mandateService;
    MandatePullScheduler scheduler;

    private User user;

    @BeforeEach
    void setup() {
        user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        user.setName("Test User");
        user.setMandateStatus(MandateStatus.NOT_SET);
        user.setMandateReferenceId("NACH-REF-001");

        mandateService = new MandateService(userRepository, nachMandateClientForService, userService);
        scheduler = new MandatePullScheduler(
                mandatePullRepository, statementRepository,
                nachMandateClient, poolService, notificationService);
    }

    // -------------------------------------------------------
    // MandateService.setupMandate
    // -------------------------------------------------------
    @Test
    void setupMandate_setsActiveStatusAndStoresReference() {
        when(userService.findById(user.getId())).thenReturn(user);
        when(nachMandateClientForService.setupMandate(any(), anyString()))
                .thenReturn(new MandateSetupResult("NACH-NEW-001", "SUCCESS"));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        MandateSetupRequest req = new MandateSetupRequest();
        req.setBankAccountNumber("1234567890");
        req.setIfscCode("HDFC0001234");

        var response = mandateService.setupMandate(user.getId(), req);

        assertThat(user.getMandateStatus()).isEqualTo(MandateStatus.ACTIVE);
        assertThat(user.getMandateReferenceId()).isEqualTo("NACH-NEW-001");
        assertThat(response.getMandateStatus()).isEqualTo(MandateStatus.ACTIVE);
    }

    @Test
    void pauseMandate_changeStatusToPaused() {
        user.setMandateStatus(MandateStatus.ACTIVE);
        when(userService.findById(user.getId())).thenReturn(user);
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        mandateService.pauseMandate(user.getId());

        assertThat(user.getMandateStatus()).isEqualTo(MandateStatus.PAUSED);
    }

    @Test
    void resumeMandate_changeStatusToActive() {
        user.setMandateStatus(MandateStatus.PAUSED);
        when(userService.findById(user.getId())).thenReturn(user);
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        mandateService.resumeMandate(user.getId());

        assertThat(user.getMandateStatus()).isEqualTo(MandateStatus.ACTIVE);
    }

    // -------------------------------------------------------
    // MandatePullScheduler — retry logic (max 2 retries)
    // -------------------------------------------------------
    @Test
    void processPull_onSecondFailureMarksPullFailedAndSendsEmail() {
        MandatePull pull = makePull(1); // already failed once → retryCount will become 2

        when(nachMandateClient.pullFunds(anyString(), any(), any()))
                .thenThrow(new RuntimeException("Bank rejected NACH pull"));
        when(mandatePullRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.processPull(pull);

        assertThat(pull.getStatus()).isEqualTo(MandatePullStatus.FAILED);
        verify(notificationService).sendMandateFailureEmail(any(), any());
    }

    @Test
    void processPull_onFirstFailureReschedulesForTomorrow() {
        MandatePull pull = makePull(0); // first failure → retryCount becomes 1

        when(nachMandateClient.pullFunds(anyString(), any(), any()))
                .thenThrow(new RuntimeException("Bank timeout"));
        when(mandatePullRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.processPull(pull);

        assertThat(pull.getRetryCount()).isEqualTo(1);
        assertThat(pull.getScheduledDate()).isEqualTo(LocalDate.now().plusDays(1));
        assertThat(pull.getStatus()).isEqualTo(MandatePullStatus.SCHEDULED);
        verify(notificationService, never()).sendMandateFailureEmail(any(), any());
    }

    @Test
    void processPull_onSuccessMarksSuccessAndAddsToPool() {
        MandatePull pull = makePull(0);
        CardStatement stmt = new CardStatement();
        stmt.setId(UUID.randomUUID());
        pull.setCardStatement(stmt);

        when(nachMandateClient.pullFunds(anyString(), any(), any()))
                .thenReturn(new MandatePullResult("NACH-PULL-001", "SUCCESS"));
        when(mandatePullRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(statementRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        scheduler.processPull(pull);

        assertThat(pull.getStatus()).isEqualTo(MandatePullStatus.SUCCESS);
        verify(poolService).addToPool(eq(user), eq(stmt), eq(pull.getPullAmount()));
        verify(notificationService, never()).sendMandateFailureEmail(any(), any());
    }

    // -------------------------------------------------------
    // Helpers
    // -------------------------------------------------------
    private MandatePull makePull(int retryCount) {
        MandatePull p = new MandatePull();
        p.setId(UUID.randomUUID());
        p.setUser(user);
        p.setPullAmount(new BigDecimal("15000"));
        p.setScheduledDate(LocalDate.now());
        p.setStatus(MandatePullStatus.SCHEDULED);
        p.setRetryCount(retryCount);
        p.setNachReferenceId("NACH-REF-001");
        return p;
    }
}
