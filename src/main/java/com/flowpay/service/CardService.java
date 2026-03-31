package com.flowpay.service;

import com.flowpay.dto.request.CreateCardRequest;
import com.flowpay.dto.request.UpdateCardRequest;
import com.flowpay.dto.response.CardResponse;
import com.flowpay.dto.response.PaymentResponse;
import com.flowpay.dto.response.StatementResponse;
import com.flowpay.entity.CardStatement;
import com.flowpay.entity.CreditCard;
import com.flowpay.entity.User;
import com.flowpay.exception.ResourceNotFoundException;
import com.flowpay.mapper.CardMapper;
import com.flowpay.mapper.StatementMapper;
import com.flowpay.repository.CardStatementRepository;
import com.flowpay.repository.CreditCardRepository;
import com.flowpay.repository.PaymentTransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CardService {

    private final CreditCardRepository cardRepository;
    private final CardStatementRepository statementRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final UserService userService;
    private final StatementService statementService;
    private final CardMapper cardMapper;
    private final StatementMapper statementMapper;

    @Transactional
    public CardResponse createCard(UUID userId, CreateCardRequest request) {
        User user = userService.findById(userId);

        CreditCard card = CreditCard.builder()
                .user(user)
                .bankName(request.getBankName())
                .cardNickname(request.getCardNickname())
                .last4Digits(request.getLast4Digits())
                .billingCycleStartDay(request.getBillingCycleStartDay())
                .dueDayOfMonth(request.getDueDayOfMonth())
                .creditLimit(request.getCreditLimit() != null ? request.getCreditLimit() : BigDecimal.ZERO)
                .statementFetchMethod(request.getStatementFetchMethod())
                .build();

        return cardMapper.toCardResponse(cardRepository.save(card));
    }

    @Transactional(readOnly = true)
    public List<CardResponse> getUserCards(UUID userId) {
        User user = userService.findById(userId);
        return cardRepository.findByUserAndIsActiveTrue(user).stream()
                .map(cardMapper::toCardResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CardResponse getCard(UUID userId, UUID cardId) {
        User user = userService.findById(userId);
        CreditCard card = cardRepository.findByIdAndUser(cardId, user)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));
        return cardMapper.toCardResponse(card);
    }

    @Transactional
    public CardResponse updateCard(UUID userId, UUID cardId, UpdateCardRequest request) {
        User user = userService.findById(userId);
        CreditCard card = cardRepository.findByIdAndUser(cardId, user)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));

        if (request.getBankName() != null) card.setBankName(request.getBankName());
        if (request.getCardNickname() != null) card.setCardNickname(request.getCardNickname());
        if (request.getLast4Digits() != null) card.setLast4Digits(request.getLast4Digits());
        if (request.getBillingCycleStartDay() != null) card.setBillingCycleStartDay(request.getBillingCycleStartDay());
        if (request.getDueDayOfMonth() != null) card.setDueDayOfMonth(request.getDueDayOfMonth());
        if (request.getCreditLimit() != null) card.setCreditLimit(request.getCreditLimit());
        if (request.getStatementFetchMethod() != null) card.setStatementFetchMethod(request.getStatementFetchMethod());

        return cardMapper.toCardResponse(cardRepository.save(card));
    }

    @Transactional
    public void deleteCard(UUID userId, UUID cardId) {
        User user = userService.findById(userId);
        CreditCard card = cardRepository.findByIdAndUser(cardId, user)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));
        card.setActive(false);
        cardRepository.save(card);
        log.info("Card {} deactivated for user {}", cardId, userId);
    }

    @Transactional
    public StatementResponse syncCard(UUID userId, UUID cardId) {
        User user = userService.findById(userId);
        cardRepository.findByIdAndUser(cardId, user)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));

        CardStatement statement = statementService.fetchAndSaveStatement(cardId);
        statementService.scheduleMandatePull(statement);
        return statementMapper.toStatementResponse(statement);
    }

    @Transactional(readOnly = true)
    public List<StatementResponse> getStatements(UUID userId, UUID cardId) {
        User user = userService.findById(userId);
        CreditCard card = cardRepository.findByIdAndUser(cardId, user)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));
        return statementRepository.findByCardOrderByStatementMonthDesc(card).stream()
                .map(statementMapper::toStatementResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPayments(UUID userId, UUID cardId) {
        User user = userService.findById(userId);
        cardRepository.findByIdAndUser(cardId, user)
                .orElseThrow(() -> new ResourceNotFoundException("CreditCard", "id", cardId));
        return paymentTransactionRepository.findByCardId(cardId).stream()
                .map(pt -> PaymentResponse.builder()
                        .id(pt.getId())
                        .statementId(pt.getCardStatement().getId())
                        .statementMonth(pt.getCardStatement().getStatementMonth())
                        .amount(pt.getAmount())
                        .paymentMethod(pt.getPaymentMethod())
                        .bankReferenceId(pt.getBankReferenceId())
                        .status(pt.getStatus())
                        .initiatedAt(pt.getInitiatedAt())
                        .completedAt(pt.getCompletedAt())
                        .build())
                .toList();
    }
}
