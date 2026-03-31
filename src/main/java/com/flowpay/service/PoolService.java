package com.flowpay.service;

import com.flowpay.config.AppProperties;
import com.flowpay.dto.response.*;
import com.flowpay.entity.*;
import com.flowpay.enums.PoolLedgerStatus;
import com.flowpay.mapper.PoolMapper;
import com.flowpay.repository.*;
import com.flowpay.util.PoolCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PoolService {

    private final PoolAccountRepository poolAccountRepository;
    private final PoolLedgerRepository poolLedgerRepository;
    private final PoolLiquidityLogRepository liquidityLogRepository;
    private final CardStatementRepository statementRepository;
    private final PoolMapper poolMapper;
    private final AppProperties appProperties;

    @Transactional
    public PoolLedger addToPool(User user, CardStatement cardStatement, BigDecimal amount) {
        PoolAccount pool = getPoolWithLock();
        pool.setLiquidBalance(pool.getLiquidBalance().add(amount));
        pool.setTotalCorpus(pool.getTotalCorpus().add(amount));
        pool.setLastUpdatedAt(LocalDateTime.now());
        recalculateLiquidityRatio(pool);
        poolAccountRepository.save(pool);

        PoolLedger ledger = PoolLedger.builder()
                .user(user)
                .cardStatement(cardStatement)
                .depositAmount(amount)
                .depositedAt(LocalDateTime.now())
                .status(PoolLedgerStatus.DEPOSITED)
                .build();

        return poolLedgerRepository.save(ledger);
    }

    @Transactional
    public void allocateLedgerEntries(User beneficiaryUser, BigDecimal amountNeeded) {
        List<PoolLedger> deposited = poolLedgerRepository
                .findByStatusOrderByDepositedAtAsc(PoolLedgerStatus.DEPOSITED);

        BigDecimal remaining = amountNeeded;
        for (PoolLedger entry : deposited) {
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) break;

            entry.setStatus(PoolLedgerStatus.ALLOCATED);
            entry.setUsedForPayment(true);
            entry.setUsedForUser(beneficiaryUser);
            entry.setUsedAt(LocalDateTime.now());
            poolLedgerRepository.save(entry);

            remaining = remaining.subtract(entry.getDepositAmount());
        }
    }

    @Transactional
    public void recalculateAndUpdatePool() {
        PoolAccount pool = getPoolWithLock();
        recalculateLiquidityRatio(pool);
        pool.setLastUpdatedAt(LocalDateTime.now());
        poolAccountRepository.save(pool);
        createLiquidityLog(pool);
    }

    @Transactional(readOnly = true)
    public PoolAccount getPoolAccount() {
        return poolAccountRepository.findSingleton()
                .orElseThrow(() -> new RuntimeException("Pool account not initialised"));
    }

    @Transactional(readOnly = true)
    public List<PoolContributionResponse> getMyContributions(UUID userId) {
        return poolLedgerRepository.findByUserIdOrderByDepositedAtDesc(userId).stream()
                .map(ledger -> {
                    PoolContributionResponse r = poolMapper.toPoolContributionResponse(ledger);
                    if (ledger.getUsedForUser() != null) {
                        r.setFundedUserMaskedName(maskName(ledger.getUsedForUser().getName()));
                    }
                    if (ledger.getCardStatement() != null) {
                        r.setFundedBillAmount(ledger.getCardStatement().getTotalDue());
                    }
                    return r;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PoolPaymentResponse> getMyPayments(UUID userId) {
        return statementRepository.findByCardUserId(userId).stream()
                .map(stmt -> {
                    List<PoolLedger> fundingEntries = poolLedgerRepository
                            .findByStatusOrderByDepositedAtAsc(PoolLedgerStatus.ALLOCATED).stream()
                            .filter(pl -> pl.getUsedForUser() != null
                                    && pl.getUsedForUser().getId().equals(UUID.fromString(userId.toString()))
                                    && pl.getCardStatement() != null
                                    && pl.getCardStatement().getId().equals(stmt.getId()))
                            .toList();

                    List<FundedByUserResponse> fundedBy = fundingEntries.stream()
                            .map(pl -> FundedByUserResponse.builder()
                                    .maskedName(maskName(pl.getUser().getName()))
                                    .contribution(pl.getDepositAmount())
                                    .build())
                            .toList();

                    return PoolPaymentResponse.builder()
                            .statementMonth(stmt.getStatementMonth())
                            .totalDue(stmt.getTotalDue())
                            .dueDate(stmt.getDueDate())
                            .paymentStatus(stmt.getPaymentStatus())
                            .paidFromPool(stmt.isPaidFromPool())
                            .fundedByUsers(fundedBy)
                            .build();
                })
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public PoolStatusResponse getPoolStatus() {
        return poolMapper.toPoolStatusResponse(getPoolAccount());
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<PoolLedgerResponse> getPoolLedger(Pageable pageable) {
        return poolLedgerRepository.findAll(pageable)
                .map(poolMapper::toPoolLedgerResponse);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<LiquidityLogResponse> getLiquidityLog(int days) {
        LocalDateTime since = LocalDateTime.now().minusDays(days);
        return liquidityLogRepository.findByRecordedAtAfterOrderByRecordedAtDesc(since).stream()
                .map(log -> LiquidityLogResponse.builder()
                        .recordedAt(log.getRecordedAt())
                        .liquidityRatio(log.getLiquidityRatio())
                        .status(log.getPoolStatus())
                        .liquidBalance(log.getLiquidBalance())
                        .investedBalance(log.getInvestedBalance())
                        .totalCorpus(log.getTotalCorpus())
                        .build())
                .toList();
    }

    public void createLiquidityLog(PoolAccount pool) {
        PoolLiquidityLog logEntry = PoolLiquidityLog.builder()
                .liquidityRatio(pool.getLiquidityRatio())
                .liquidBalance(pool.getLiquidBalance())
                .investedBalance(pool.getInvestedBalance())
                .totalCorpus(pool.getTotalCorpus())
                .poolStatus(pool.getStatus())
                .recordedAt(LocalDateTime.now())
                .build();
        liquidityLogRepository.save(logEntry);
    }

    private void recalculateLiquidityRatio(PoolAccount pool) {
        BigDecimal ratio = PoolCalculator.calculateLiquidityRatio(
                pool.getLiquidBalance(), pool.getTotalCorpus());
        pool.setLiquidityRatio(ratio);
        pool.setStatus(PoolCalculator.determinePoolStatus(ratio,
                appProperties.getPool().getLiquidityGreenThreshold(),
                appProperties.getPool().getLiquidityRedThreshold()));
    }

    public PoolAccount getPoolWithLock() {
        return poolAccountRepository.findByIdWithLock()
                .orElseThrow(() -> new RuntimeException("Pool account not initialised"));
    }

    private String maskName(String name) {
        if (name == null || name.length() < 2) return "***";
        return name.charAt(0) + "***" + name.charAt(name.length() - 1);
    }
}
