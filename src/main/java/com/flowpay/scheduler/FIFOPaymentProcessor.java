package com.flowpay.scheduler;

import com.flowpay.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class FIFOPaymentProcessor {

    private final PaymentService paymentService;

    @Scheduled(cron = "0 0 7 * * *")
    public void processPendingPayments() {
        log.info("FIFOPaymentProcessor: starting daily FIFO payment run");
        paymentService.processAllPendingPayments();
        log.info("FIFOPaymentProcessor: daily FIFO payment run complete");
    }
}
