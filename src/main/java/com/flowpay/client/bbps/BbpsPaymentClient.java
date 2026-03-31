package com.flowpay.client.bbps;

import java.math.BigDecimal;

public interface BbpsPaymentClient {
    BillPaymentResult payBill(String last4Digits, String bankName, BigDecimal amount);
}
