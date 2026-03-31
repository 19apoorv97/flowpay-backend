package com.flowpay.scheduler;

import com.flowpay.entity.PoolAccount;
import com.flowpay.enums.PoolStatus;
import com.flowpay.service.NotificationService;
import com.flowpay.service.PoolService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LiquidityMonitor {

    private final PoolService poolService;
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 8 * * *")
    public void monitorLiquidity() {
        poolService.recalculateAndUpdatePool();
        PoolAccount pool = poolService.getPoolAccount();
        log.info("LiquidityMonitor: ratio={}%, status={}", pool.getLiquidityRatio(), pool.getStatus());

        if (pool.getStatus() == PoolStatus.RED) {
            notificationService.sendPoolRedAlert(pool.getLiquidityRatio().doubleValue());
            log.warn("ALERT: Pool status is RED — liquidity ratio={}%", pool.getLiquidityRatio());
        }
    }
}
