package com.flowpay.client.aa;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.UUID;

@Component
@Primary
@Slf4j
public class MockAccountAggregatorClient implements AccountAggregatorClient {

    private static final Random RANDOM = new Random();
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    @Override
    public CardStatementDTO fetchStatement(UUID cardId) {
        BigDecimal totalDue = BigDecimal.valueOf(5000 + RANDOM.nextInt(45001));
        BigDecimal minimumDue = totalDue.multiply(BigDecimal.valueOf(0.05)).setScale(2, java.math.RoundingMode.HALF_UP);
        BigDecimal totalSpend = totalDue.multiply(BigDecimal.valueOf(1.1)).setScale(2, java.math.RoundingMode.HALF_UP);
        LocalDate statementDate = LocalDate.now();
        LocalDate dueDate = statementDate.plusDays(30);

        log.info("Mock AA: fetch statement for card {} → totalDue=₹{}", cardId, totalDue);

        return CardStatementDTO.builder()
                .statementMonth(statementDate.format(MONTH_FORMATTER))
                .totalDue(totalDue)
                .minimumDue(minimumDue)
                .totalSpend(totalSpend)
                .statementDate(statementDate)
                .dueDate(dueDate)
                .build();
    }
}
