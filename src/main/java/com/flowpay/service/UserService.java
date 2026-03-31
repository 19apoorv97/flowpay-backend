package com.flowpay.service;

import com.flowpay.dto.request.UpdateUserRequest;
import com.flowpay.dto.response.*;
import com.flowpay.entity.CardStatement;
import com.flowpay.entity.User;
import com.flowpay.enums.PaymentStatus;
import com.flowpay.enums.PoolStatus;
import com.flowpay.enums.Role;
import com.flowpay.exception.ResourceNotFoundException;
import com.flowpay.mapper.CashbackMapper;
import com.flowpay.mapper.UserMapper;
import com.flowpay.repository.*;
import com.flowpay.util.DateUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final CreditCardRepository cardRepository;
    private final CardStatementRepository statementRepository;
    private final PoolLedgerRepository poolLedgerRepository;
    private final CashbackLedgerRepository cashbackLedgerRepository;
    private final PoolAccountRepository poolAccountRepository;
    private final UserMapper userMapper;
    private final CashbackMapper cashbackMapper;

    @Transactional(readOnly = true)
    public UserResponse getMe(UUID userId) {
        return userMapper.toUserResponse(findById(userId));
    }

    @Transactional
    public UserResponse updateMe(UUID userId, UpdateUserRequest request) {
        User user = findById(userId);
        if (request.getName() != null) user.setName(request.getName());
        if (request.getPhone() != null) user.setPhone(request.getPhone());
        return userMapper.toUserResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(UUID userId) {
        User user = findById(userId);
        int activeCards = cardRepository.findByUserAndIsActiveTrue(user).size();

        List<CardStatement> userStatements = statementRepository.findByCardUserId(userId);
        List<UpcomingBillResponse> upcomingBills = new ArrayList<>();
        LocalDate nextDueDate = null;
        BigDecimal nextDueAmount = null;

        for (CardStatement stmt : userStatements) {
            if (stmt.getPaymentStatus() == PaymentStatus.PENDING
                    || stmt.getPaymentStatus() == PaymentStatus.SCHEDULED) {
                upcomingBills.add(UpcomingBillResponse.builder()
                        .cardNickname(stmt.getCard().getCardNickname())
                        .bankName(stmt.getCard().getBankName())
                        .last4Digits(stmt.getCard().getLast4Digits())
                        .dueDate(stmt.getDueDate())
                        .amount(stmt.getTotalDue())
                        .status(stmt.getPaymentStatus())
                        .build());
                if (nextDueDate == null || stmt.getDueDate().isBefore(nextDueDate)) {
                    nextDueDate = stmt.getDueDate();
                    nextDueAmount = stmt.getTotalDue();
                }
            }
        }

        long currentMonthPaid = userStatements.stream()
                .filter(s -> s.getPaymentStatus() == PaymentStatus.PAID
                        && s.getStatementMonth().equals(DateUtil.currentMonthString()))
                .count();

        BigDecimal totalContributed = poolLedgerRepository.sumDepositsByUserId(userId);
        BigDecimal totalCashback = cashbackLedgerRepository.sumNetCashbackByUserId(userId);

        PoolStatus poolStatus = poolAccountRepository.findSingleton()
                .map(p -> p.getStatus())
                .orElse(PoolStatus.GREEN);

        return DashboardResponse.builder()
                .walletBalance(user.getWalletBalance())
                .totalContributedToPool(totalContributed)
                .totalCashbackEarned(totalCashback)
                .activeCards(activeCards)
                .nextDueDate(nextDueDate)
                .nextDueAmount(nextDueAmount)
                .currentMonthBillsPaid((int) currentMonthPaid)
                .poolStatus(poolStatus)
                .upcomingBills(upcomingBills)
                .build();
    }

    @Transactional(readOnly = true)
    public WalletResponse getWallet(UUID userId) {
        User user = findById(userId);
        List<CashbackHistoryResponse> history = cashbackLedgerRepository
                .findByUserOrderByMonthDesc(user).stream()
                .map(cashbackMapper::toCashbackHistoryResponse)
                .toList();
        return WalletResponse.builder()
                .walletBalance(user.getWalletBalance())
                .cashbackHistory(history)
                .build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<AdminUserResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(user -> {
            AdminUserResponse response = userMapper.toAdminUserResponse(user);
            response.setTotalContribution(poolLedgerRepository.sumDepositsByUserId(user.getId()));
            return response;
        });
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public AdminUserResponse getUserById(UUID userId) {
        User user = findById(userId);
        AdminUserResponse response = userMapper.toAdminUserResponse(user);
        response.setTotalContribution(poolLedgerRepository.sumDepositsByUserId(userId));
        return response;
    }

    public User findById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }

    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
    }

    @Transactional(readOnly = true)
    public List<User> findAllAdmins() {
        return userRepository.findAllByRole(Role.ADMIN);
    }
}
