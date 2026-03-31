package com.flowpay.service;

import com.flowpay.client.aa.AccountAggregatorClient;
import com.flowpay.client.aa.CardStatementDTO;
import com.flowpay.dto.request.ManualStatementRequest;
import com.flowpay.dto.request.SmsWebhookRequest;
import com.flowpay.entity.CardStatement;
import com.flowpay.entity.CreditCard;
import com.flowpay.entity.MandatePull;
import com.flowpay.enums.MandatePullStatus;
import com.flowpay.enums.PaymentStatus;
import com.flowpay.exception.ResourceNotFoundException;
import com.flowpay.repository.CardStatementRepository;
import com.flowpay.repository.CreditCardRepository;
import com.flowpay.repository.MandatePullRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class StatementService {

    private final AccountAggregatorClient accountAggregatorClient;
    private final CardStatementRepository statementRepository;
    private final CreditCardRepository cardRepository;
    private final MandatePullRepository mandatePullRepository;

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final Pattern SMS_AMOUNT_PATTERN =
            Pattern.compile("(?i)(?:statement|bill|due|amount)[:\\s]+(?:Rs\\.?|INR|₹)?\\s*([\\d,]+(?:\\.\\d{1,2})?)");

    @Transactional
    public CardStatement fetchAndSaveStatement(UUID cardId) {
        CreditCard card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));

        CardStatementDTO dto = accountAggregatorClient.fetchStatement(cardId);

        CardStatement statement = statementRepository
                .findByCardAndStatementMonth(card, dto.getStatementMonth())
                .orElse(CardStatement.builder().card(card).build());

        statement.setStatementMonth(dto.getStatementMonth());
        statement.setTotalDue(dto.getTotalDue());
        statement.setMinimumDue(dto.getMinimumDue());
        statement.setTotalSpend(dto.getTotalSpend());
        statement.setStatementDate(dto.getStatementDate());
        statement.setDueDate(dto.getDueDate());
        statement.setPaymentStatus(PaymentStatus.PENDING);

        statement = statementRepository.save(statement);

        card.setLastStatementAmount(dto.getTotalDue());
        cardRepository.save(card);

        log.info("Saved statement for card {} — month={}, totalDue=₹{}",
                cardId, dto.getStatementMonth(), dto.getTotalDue());
        return statement;
    }

    @Transactional
    public CardStatement saveManualStatement(UUID cardId, ManualStatementRequest request) {
        CreditCard card = cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));

        CardStatement statement = statementRepository
                .findByCardAndStatementMonth(card, request.getStatementMonth())
                .orElse(CardStatement.builder().card(card).build());

        statement.setStatementMonth(request.getStatementMonth());
        statement.setTotalDue(request.getTotalDue());
        statement.setMinimumDue(request.getMinimumDue());
        statement.setTotalSpend(request.getTotalSpend());
        statement.setStatementDate(request.getStatementDate());
        statement.setDueDate(request.getDueDate());
        statement.setPaymentStatus(PaymentStatus.PENDING);

        return statementRepository.save(statement);
    }

    @Transactional
    public MandatePull scheduleMandatePull(CardStatement statement) {
        MandatePull existing = mandatePullRepository.findByCardStatement(statement).orElse(null);
        if (existing != null && existing.getStatus() == MandatePullStatus.SCHEDULED) {
            return existing;
        }

        MandatePull pull = MandatePull.builder()
                .user(statement.getCard().getUser())
                .cardStatement(statement)
                .pullAmount(statement.getTotalDue())
                .scheduledDate(statement.getStatementDate() != null
                        ? statement.getStatementDate()
                        : LocalDate.now())
                .status(MandatePullStatus.SCHEDULED)
                .build();

        pull = mandatePullRepository.save(pull);
        statement.setPaymentStatus(PaymentStatus.SCHEDULED);
        statementRepository.save(statement);

        log.info("Scheduled mandate pull for statement {} — amount=₹{}, date={}",
                statement.getId(), pull.getPullAmount(), pull.getScheduledDate());
        return pull;
    }

    @Transactional
    public CardStatement parseSmsBill(SmsWebhookRequest request) {
        BigDecimal amount = extractAmountFromSms(request.getSmsText());
        if (amount == null) {
            log.warn("Could not parse amount from SMS: {}", request.getSmsText());
            return null;
        }

        CreditCard card = cardRepository
                .findAllByIsActiveTrue().stream()
                .filter(c -> c.getLast4Digits().equals(request.getCardLast4())
                        && c.getUser().getId().equals(request.getUserId()))
                .findFirst()
                .orElse(null);

        if (card == null) {
            log.warn("No active card found for userId={} last4={}", request.getUserId(), request.getCardLast4());
            return null;
        }

        String month = request.getReceivedAt() != null
                ? request.getReceivedAt().format(MONTH_FORMATTER)
                : LocalDate.now().format(MONTH_FORMATTER);

        CardStatement statement = statementRepository
                .findByCardAndStatementMonth(card, month)
                .orElse(CardStatement.builder().card(card).build());

        statement.setStatementMonth(month);
        statement.setTotalDue(amount);
        statement.setStatementDate(LocalDate.now());
        statement.setDueDate(LocalDate.now().plusDays(20));
        statement.setPaymentStatus(PaymentStatus.PENDING);

        return statementRepository.save(statement);
    }

    private BigDecimal extractAmountFromSms(String smsText) {
        if (smsText == null) return null;
        Matcher matcher = SMS_AMOUNT_PATTERN.matcher(smsText);
        if (matcher.find()) {
            String amountStr = matcher.group(1).replace(",", "");
            try {
                return new BigDecimal(amountStr);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

}
