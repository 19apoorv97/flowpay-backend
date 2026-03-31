package com.flowpay.scheduler;

import com.flowpay.entity.CardStatement;
import com.flowpay.entity.CreditCard;
import com.flowpay.enums.StatementFetchMethod;
import com.flowpay.repository.CreditCardRepository;
import com.flowpay.service.StatementService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class StatementSyncJob {

    private final CreditCardRepository cardRepository;
    private final StatementService statementService;

    @Scheduled(cron = "0 0 10 1 * *")
    public void syncStatements() {
        List<CreditCard> aaCards = cardRepository
                .findByIsActiveTrueAndStatementFetchMethod(StatementFetchMethod.AA);

        log.info("StatementSyncJob: syncing {} AA cards", aaCards.size());

        for (CreditCard card : aaCards) {
            try {
                CardStatement statement = statementService.fetchAndSaveStatement(card.getId());
                statementService.scheduleMandatePull(statement);
                log.info("Synced statement for card {} (user={})",
                        card.getId(), card.getUser().getEmail());
            } catch (Exception e) {
                log.error("Failed to sync statement for card {}: {}", card.getId(), e.getMessage());
            }
        }
    }
}
