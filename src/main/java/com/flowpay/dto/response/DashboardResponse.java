package com.flowpay.dto.response;

import com.flowpay.enums.PoolStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
public class DashboardResponse {
    private BigDecimal walletBalance;
    private BigDecimal totalContributedToPool;
    private BigDecimal totalCashbackEarned;
    private int activeCards;
    private LocalDate nextDueDate;
    private BigDecimal nextDueAmount;
    private int currentMonthBillsPaid;
    private PoolStatus poolStatus;
    private List<UpcomingBillResponse> upcomingBills;
}
