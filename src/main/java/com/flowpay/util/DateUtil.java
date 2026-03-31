package com.flowpay.util;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

public class DateUtil {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private DateUtil() {}

    public static String currentMonthString() {
        return YearMonth.now().format(MONTH_FORMATTER);
    }

    public static String previousMonthString() {
        return YearMonth.now().minusMonths(1).format(MONTH_FORMATTER);
    }

    public static LocalDateTime previousMonthStart() {
        YearMonth prev = YearMonth.now().minusMonths(1);
        return prev.atDay(1).atStartOfDay();
    }

    public static LocalDateTime previousMonthEnd() {
        YearMonth prev = YearMonth.now().minusMonths(1);
        return prev.atEndOfMonth().atTime(23, 59, 59);
    }

    public static LocalDateTime currentMonthStart() {
        YearMonth current = YearMonth.now();
        return current.atDay(1).atStartOfDay();
    }

    public static String formatMonth(YearMonth yearMonth) {
        return yearMonth.format(MONTH_FORMATTER);
    }

    public static YearMonth parseMonth(String month) {
        return YearMonth.parse(month, MONTH_FORMATTER);
    }
}
