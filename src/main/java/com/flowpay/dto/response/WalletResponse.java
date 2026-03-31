package com.flowpay.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class WalletResponse {
    private BigDecimal walletBalance;
    private List<CashbackHistoryResponse> cashbackHistory;
}
