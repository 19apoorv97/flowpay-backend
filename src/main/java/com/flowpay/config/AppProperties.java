package com.flowpay.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    private Pool pool = new Pool();
    private Bond bond = new Bond();
    private Cashback cashback = new Cashback();
    private Cors cors = new Cors();
    private Mail mail = new Mail();

    @Getter
    @Setter
    public static class Pool {
        private double liquidityGreenThreshold = 15.0;
        private double liquidityRedThreshold = 5.0;
        private double minimumLiquidReservePercent = 20.0;
        private long minimumBondInvestment = 10000;
    }

    @Getter
    @Setter
    public static class Bond {
        private double mockRate = 12.0;
        private int defaultTenureMonths = 12;
    }

    @Getter
    @Setter
    public static class Cashback {
        private double userSharePercent = 60.0;
        private double platformSharePercent = 40.0;
    }

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:3000";
    }

    @Getter
    @Setter
    public static class Mail {
        private String from = "noreply@flowpay.com";
        private String adminEmail = "admin@flowpay.com";
    }
}
