package com.flowpay.scheduler;

import com.flowpay.client.nach.MandatePullResult;
import com.flowpay.client.nach.NachMandateClient;
import com.flowpay.entity.MandatePull;
import com.flowpay.enums.MandatePullStatus;
import com.flowpay.enums.PaymentStatus;
import com.flowpay.repository.CardStatementRepository;
import com.flowpay.repository.MandatePullRepository;
import com.flowpay.service.NotificationService;
import com.flowpay.service.PoolService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class MandatePullScheduler {

    private final MandatePullRepository mandatePullRepository;
    private final CardStatementRepository statementRepository;
    private final NachMandateClient nachMandateClient;
    private final PoolService poolService;
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 6 * * *")
    @Transactional
    public void processMandatePulls() {
        LocalDate today = LocalDate.now();
        List<MandatePull> pulls = mandatePullRepository
                .findByScheduledDateAndStatus(today, MandatePullStatus.SCHEDULED);

        log.info("MandatePullScheduler: processing {} pulls for {}", pulls.size(), today);

        for (MandatePull pull : pulls) {
            processPull(pull);
        }
    }

    public void processPull(MandatePull pull) {
        try {
            MandatePullResult result = nachMandateClient.pullFunds(
                    pull.getUser().getMandateReferenceId(),
                    pull.getPullAmount(),
                    pull.getScheduledDate());

            if ("SUCCESS".equals(result.getStatus())) {
                pull.setStatus(MandatePullStatus.SUCCESS);
                pull.setNachReferenceId(result.getNachRef());
                pull.setExecutedAt(LocalDateTime.now());
                mandatePullRepository.save(pull);

                poolService.addToPool(pull.getUser(), pull.getCardStatement(), pull.getPullAmount());

                pull.getCardStatement().setPaymentStatus(PaymentStatus.SCHEDULED);
                statementRepository.save(pull.getCardStatement());

                log.info("Mandate pull SUCCESS for user {} — ₹{}", pull.getUser().getEmail(), pull.getPullAmount());
            } else {
                handlePullFailure(pull);
            }
        } catch (Exception e) {
            log.error("Error processing mandate pull {}: {}", pull.getId(), e.getMessage());
            handlePullFailure(pull);
        }
    }

    private void handlePullFailure(MandatePull pull) {
        pull.setRetryCount(pull.getRetryCount() + 1);

        if (pull.getRetryCount() >= 2) {
            pull.setStatus(MandatePullStatus.FAILED);
            mandatePullRepository.save(pull);
            notificationService.sendMandateFailureEmail(pull.getUser(), pull);
            log.warn("Mandate pull FAILED for user {} after {} retries", pull.getUser().getEmail(), pull.getRetryCount());
        } else {
            pull.setScheduledDate(pull.getScheduledDate().plusDays(1));
            mandatePullRepository.save(pull);
            log.warn("Mandate pull for user {} failed — retry {} scheduled for {}",
                    pull.getUser().getEmail(), pull.getRetryCount(), pull.getScheduledDate());
        }
    }
}
