package com.flowpay.client.nach;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface NachMandateClient {
    MandateSetupResult setupMandate(UUID userId, String bankAccountNumber);
    MandatePullResult pullFunds(String mandateRef, BigDecimal amount, LocalDate date);
}
