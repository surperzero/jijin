package com.xianmu.trade.util;

import java.time.DayOfWeek;
import java.time.LocalDate;

public class TradingDayUtil {

    public static LocalDate nextTradingDay(LocalDate from) {
        return nextNTradingDay(from, 1);
    }

    /**
     * 计算从 from 开始的第 n 个交易日
     * T+1: n=1, T+2: n=2
     */
    public static LocalDate nextNTradingDay(LocalDate from, int n) {
        LocalDate next = from;
        int count = 0;
        while (count < n) {
            next = next.plusDays(1);
            if (isTradingDay(next)) {
                count++;
            }
        }
        return next;
    }

    public static boolean isTradingDay(LocalDate date) {
        return !isNonTradingDay(date);
    }

    private static boolean isNonTradingDay(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }
}
