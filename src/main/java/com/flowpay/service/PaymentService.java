package com.flowpay.service;

import com.flowpay.client.bbps.BbpsPaymentClient;
import com.flowpay.client.bbps.BillPaymentResult;
import com.flowpay.dto.request.PaymentResultWebhookRequest;
import com.flowpay.entity.*;
import com.flowpay.enums.PaymentMethod;
import com.flowpay.enums.PaymentStatus;
import com.flowpay.enums.TransactionStatus;
import com.flowpay.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final BbpsPaymentClient bbpsPaymentClient;
    private final CardStatementRepository statementRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final PoolService poolService;
    private final BondService bondService;
    private final NotificationService notificationService;

    @Transactional
    public void processAllPendingPayments() {
        List<CardStatement> pending = statementRepository.findPendingByDueDateLessThanEqual(
                List.of(PaymentStatus.PENDING, PaymentStatus.SCHEDULED),
                java.time.LocalDate.now().plusDays(1));

        log.info("FIFO payment processor: found {} pending statements", pending.size());

        for (CardStatement statement : pending) {
            try {
                payBill(statement);
            } catch (Exception e) {
                log.error("Failed to process payment for statement {}: {}", statement.getId(), e.getMessage());
                markFailed(statement, e.getMessage());
            }
        }

        poolService.recalculateAndUpdatePool();
    }

    @Transactional
    public PaymentTransaction payBill(CardStatement statement) {
        PoolAccount pool = poolService.getPoolWithLock();
        BigDecimal totalDue = statement.getTotalDue();
        User user = statement.getCard().getUser();

        PaymentTransaction tx = PaymentTransaction.builder()
                .cardStatement(statement)
                .user(user)
                .amount(totalDue)
                .paymentMethod(PaymentMethod.POOL)
                .initiatedAt(LocalDateTime.now())
                .status(TransactionStatus.INITIATED)
                .build();
        tx = transactionRepository.save(tx);

        if (pool.getLiquidBalance().compareTo(totalDue) < 0) {
            BigDecimal shortfall = totalDue.subtract(pool.getLiquidBalance());
            log.warn("Insufficient liquidity for statement {}. Shortfall: ₹{}. Attempting bond redemption.",
                    statement.getId(), shortfall);

            boolean redeemed = attemptBondRedemption(shortfall);
            if (!redeemed || poolService.getPoolAccount().getLiquidBalance().compareTo(totalDue) < 0) {
                markFailed(statement, "Insufficient pool liquidity after bond redemption attempt");
                tx.setStatus(TransactionStatus.FAILED);
                tx.setCompletedAt(LocalDateTime.now());
                transactionRepository.save(tx);
                notificationService.sendPaymentFailureAlert(
                        statement.getStatementMonth() + " (" + user.getEmail() + ")",
                        "Insufficient pool liquidity");
                return tx;
            }
            pool = poolService.getPoolWithLock();
        }

        BillPaymentResult result = bbpsPaymentClient.payBill(
                statement.getCard().getLast4Digits(),
                statement.getCard().getBankName(),
                totalDue);

        pool.setLiquidBalance(pool.getLiquidBalance().subtract(totalDue));
        pool.setLastUpdatedAt(LocalDateTime.now());

        poolService.allocateLedgerEntries(user, totalDue);

        statement.setPaymentStatus(PaymentStatus.PAID);
        statement.setPaidAt(LocalDateTime.now());
        statement.setPaidFromPool(true);
        statementRepository.save(statement);

        tx.setStatus(TransactionStatus.SUCCESS);
        tx.setBankReferenceId(result.getBankRef());
        tx.setCompletedAt(LocalDateTime.now());
        tx = transactionRepository.save(tx);

        log.info("Paid statement {} for ₹{} — bankRef={}", statement.getId(), totalDue, result.getBankRef());
        return tx;
    }

    @Transactional
    public void handlePaymentWebhook(PaymentResultWebhookRequest request) {
        Optional<PaymentTransaction> optTx = transactionRepository.findByBankReferenceId(request.getBankReferenceId());
        if (optTx.isEmpty()) {
            log.warn("No transaction found for bankRef={}", request.getBankReferenceId());
            return;
        }

        PaymentTransaction tx = optTx.get();
        if ("SUCCESS".equals(request.getStatus())) {
            tx.setStatus(TransactionStatus.SUCCESS);
        } else {
            tx.setStatus(TransactionStatus.FAILED);
        }
        tx.setCompletedAt(request.getCompletedAt());
        transactionRepository.save(tx);
        log.info("Processed payment webhook for bankRef={} → {}", request.getBankReferenceId(), request.getStatus());
    }

    public Page<PaymentTransaction> getAllTransactions(Pageable pageable) {
        return transactionRepository.findAll(pageable);
    }

    private void markFailed(CardStatement statement, String reason) {
        statement.setPaymentStatus(PaymentStatus.FAILED);
        statementRepository.save(statement);
        log.error("Statement {} marked FAILED: {}", statement.getId(), reason);
    }

    private boolean attemptBondRedemption(BigDecimal shortfall) {
        try {
            var firstActiveBond = bondService.getBonds().stream()
                    .filter(b -> b.getStatus() == com.flowpay.enums.BondStatus.ACTIVE)
                    .findFirst();
            if (firstActiveBond.isEmpty()) return false;
            bondService.redeemBond(firstActiveBond.get().getId());
            return true;
        } catch (Exception e) {
            log.error("Bond redemption failed: {}", e.getMessage());
            return false;
        }
    }
}
