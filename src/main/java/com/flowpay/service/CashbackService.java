package com.flowpay.service;

import com.flowpay.config.AppProperties;
import com.flowpay.dto.response.CashbackHistoryResponse;
import com.flowpay.dto.response.CurrentMonthCashbackResponse;
import com.flowpay.dto.response.EarningsSummaryResponse;
import com.flowpay.entity.CashbackLedger;
import com.flowpay.entity.PoolLedger;
import com.flowpay.entity.User;
import com.flowpay.enums.BondStatus;
import com.flowpay.enums.MandateStatus;
import com.flowpay.mapper.CashbackMapper;
import com.flowpay.repository.*;
import com.flowpay.util.DateUtil;
import com.flowpay.util.PoolCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CashbackService {

    private final UserRepository userRepository;
    private final CashbackLedgerRepository cashbackLedgerRepository;
    private final PoolLedgerRepository poolLedgerRepository;
    private final BondInvestmentRepository bondInvestmentRepository;
    private final NotificationService notificationService;
    private final CashbackMapper cashbackMapper;
    private final AppProperties appProperties;

    @Transactional
    public void calculateMonthlyCashback() {
        String previousMonth = DateUtil.previousMonthString();
        LocalDateTime monthStart = DateUtil.previousMonthStart();
        LocalDateTime monthEnd = DateUtil.previousMonthEnd();

        BigDecimal totalBondReturns = bondInvestmentRepository.sumAccruedInterestBetween(
                BondStatus.ACTIVE, monthStart, monthEnd);

        if (totalBondReturns.compareTo(BigDecimal.ZERO) == 0) {
            log.info("No bond returns for {} — skipping cashback calculation", previousMonth);
            return;
        }

        List<User> activeUsers = userRepository.findAllByMandateStatus(MandateStatus.ACTIVE);
        if (activeUsers.isEmpty()) {
            log.info("No active mandate users — skipping cashback calculation for {}", previousMonth);
            return;
        }

        long daysInMonth = ChronoUnit.DAYS.between(monthStart, monthEnd.plusSeconds(1));

        List<UserContribution> contributions = new ArrayList<>();
        BigDecimal totalAvgCorpus = BigDecimal.ZERO;

        for (User user : activeUsers) {
            List<PoolLedger> entries = poolLedgerRepository.findByUserAndDepositedAtBetween(
                    user, monthStart, monthEnd);
            BigDecimal avgDaily = calculateAvgDailyContribution(entries, daysInMonth);
            contributions.add(new UserContribution(user, avgDaily));
            totalAvgCorpus = totalAvgCorpus.add(avgDaily);
        }

        if (totalAvgCorpus.compareTo(BigDecimal.ZERO) == 0) {
            log.info("Zero total corpus for {} — skipping cashback", previousMonth);
            return;
        }

        double userSharePct = appProperties.getCashback().getUserSharePercent();
        double platformSharePct = appProperties.getCashback().getPlatformSharePercent();

        for (UserContribution uc : contributions) {
            BigDecimal userShare = PoolCalculator.calculateUserShare(uc.avgContribution, totalAvgCorpus);
            BigDecimal grossReturn = totalBondReturns.multiply(userShare).setScale(4, RoundingMode.HALF_UP);
            BigDecimal platformFee = PoolCalculator.calculatePlatformFee(grossReturn, platformSharePct);
            BigDecimal netCashback = PoolCalculator.calculateNetCashback(grossReturn, userSharePct);

            if (netCashback.compareTo(BigDecimal.ZERO) <= 0) continue;

            uc.user.setWalletBalance(uc.user.getWalletBalance().add(netCashback));
            userRepository.save(uc.user);

            CashbackLedger ledger = CashbackLedger.builder()
                    .user(uc.user)
                    .month(previousMonth)
                    .avgPoolContribution(uc.avgContribution)
                    .grossBondReturnShare(grossReturn)
                    .platformFeeDeducted(platformFee)
                    .netCashback(netCashback)
                    .creditedToWallet(true)
                    .creditedAt(LocalDateTime.now())
                    .build();
            cashbackLedgerRepository.save(ledger);

            notificationService.sendCashbackEmail(uc.user, ledger);
            log.info("Cashback ₹{} credited to user {}", netCashback, uc.user.getEmail());
        }
    }

    @Transactional(readOnly = true)
    public List<CashbackHistoryResponse> getCashbackHistory(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "id", userId));
        return cashbackLedgerRepository.findByUserOrderByMonthDesc(user).stream()
                .map(cashbackMapper::toCashbackHistoryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CurrentMonthCashbackResponse getCurrentMonthEstimate(UUID userId) {
        String currentMonth = DateUtil.currentMonthString();
        LocalDateTime monthStart = DateUtil.currentMonthStart();
        LocalDateTime now = LocalDateTime.now();

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new com.flowpay.exception.ResourceNotFoundException("User", "id", userId));

        long daysElapsed = Math.max(1, ChronoUnit.DAYS.between(monthStart, now));
        List<PoolLedger> entries = poolLedgerRepository.findByUserAndDepositedAtBetween(user, monthStart, now);
        BigDecimal estimatedContribution = calculateAvgDailyContribution(entries, daysElapsed);

        List<User> allActive = userRepository.findAllByMandateStatus(MandateStatus.ACTIVE);
        BigDecimal totalEstimatedCorpus = allActive.stream()
                .map(u -> {
                    List<PoolLedger> uEntries = poolLedgerRepository.findByUserAndDepositedAtBetween(u, monthStart, now);
                    return calculateAvgDailyContribution(uEntries, daysElapsed);
                })
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal userShare = totalEstimatedCorpus.compareTo(BigDecimal.ZERO) > 0
                ? PoolCalculator.calculateUserShare(estimatedContribution, totalEstimatedCorpus)
                : BigDecimal.ZERO;

        BigDecimal estimatedMonthlyBondReturn = bondInvestmentRepository
                .findByStatus(BondStatus.ACTIVE).stream()
                .map(b -> PoolCalculator.calculateDailyAccrual(b.getInvestedAmount(), b.getInterestRate())
                        .multiply(BigDecimal.valueOf(30)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal estimatedGross = estimatedMonthlyBondReturn.multiply(userShare).setScale(4, RoundingMode.HALF_UP);
        BigDecimal estimatedNet = PoolCalculator.calculateNetCashback(estimatedGross,
                appProperties.getCashback().getUserSharePercent());

        return CurrentMonthCashbackResponse.builder()
                .month(currentMonth)
                .estimatedContribution(estimatedContribution)
                .estimatedGrossReturn(estimatedGross)
                .estimatedNetCashback(estimatedNet)
                .build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<EarningsSummaryResponse> getEarningsSummary() {
        List<CashbackLedger> allLedgers = cashbackLedgerRepository.findAll();
        return allLedgers.stream()
                .map(CashbackLedger::getMonth)
                .distinct()
                .sorted()
                .map(this::buildEarningsSummary)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public EarningsSummaryResponse getEarningsByMonth(String month) {
        return buildEarningsSummary(month);
    }

    private EarningsSummaryResponse buildEarningsSummary(String month) {
        BigDecimal totalCashback = cashbackLedgerRepository.sumNetCashbackByMonth(month);
        BigDecimal platformSpread = cashbackLedgerRepository.sumPlatformFeeByMonth(month);
        BigDecimal totalBondReturns = totalCashback.add(platformSpread);
        long userCount = cashbackLedgerRepository.findByMonth(month).size();

        return EarningsSummaryResponse.builder()
                .month(month)
                .totalBondReturns(totalBondReturns)
                .totalCashbackPaid(totalCashback)
                .platformSpread(platformSpread)
                .userCount(userCount)
                .build();
    }

    private BigDecimal calculateAvgDailyContribution(List<PoolLedger> entries, long days) {
        if (entries.isEmpty() || days == 0) return BigDecimal.ZERO;
        BigDecimal total = entries.stream()
                .map(PoolLedger::getDepositAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return total.divide(BigDecimal.valueOf(days), 4, RoundingMode.HALF_UP);
    }

    private static class UserContribution {
        final User user;
        final BigDecimal avgContribution;

        UserContribution(User user, BigDecimal avgContribution) {
            this.user = user;
            this.avgContribution = avgContribution;
        }
    }
}
