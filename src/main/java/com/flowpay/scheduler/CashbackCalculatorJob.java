package com.flowpay.scheduler;

import com.flowpay.service.CashbackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CashbackCalculatorJob {

    private final CashbackService cashbackService;

    @Scheduled(cron = "0 0 9 1 * *")
    public void calculateMonthlyCashback() {
        log.info("CashbackCalculatorJob: calculating monthly cashback distributions");
        cashbackService.calculateMonthlyCashback();
        log.info("CashbackCalculatorJob: monthly cashback calculation complete");
    }
}
