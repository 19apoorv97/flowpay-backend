package com.flowpay.scheduler;

import com.flowpay.service.BondService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BondAccrualJob {

    private final BondService bondService;

    @Scheduled(cron = "0 0 10 * * *")
    public void accrueDaily() {
        log.info("BondAccrualJob: running daily interest accrual");
        bondService.accrueDaily();
        log.info("BondAccrualJob: daily accrual complete");
    }
}
