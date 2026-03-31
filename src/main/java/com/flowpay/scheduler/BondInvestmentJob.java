package com.flowpay.scheduler;

import com.flowpay.service.BondService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BondInvestmentJob {

    private final BondService bondService;

    @Scheduled(cron = "0 0 9 * * *")
    public void investSurplus() {
        log.info("BondInvestmentJob: evaluating surplus for investment");
        bondService.investSurplus().ifPresentOrElse(
                bond -> log.info("BondInvestmentJob: invested ₹{} in bond {}", bond.getInvestedAmount(), bond.getBondRef()),
                () -> log.info("BondInvestmentJob: no investment made")
        );
    }
}
