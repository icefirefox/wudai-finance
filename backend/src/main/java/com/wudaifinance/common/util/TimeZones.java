package com.wudaifinance.common.util;

import com.wudaifinance.common.exception.InvalidRequestException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

public final class TimeZones {

    private TimeZones() {
    }

    /** 按 zone 的日期统计数量，没有数据的日期不出现。 */
    public static Map<LocalDate, Long> countPerDay(Collection<Instant> times, ZoneId zone) {
        return times.stream().collect(Collectors.groupingBy(t -> LocalDate.ofInstant(t, zone), Collectors.counting()));
    }

    public static String requireValid(String zone) {
        try {
            return ZoneId.of(zone).getId();
        } catch (RuntimeException e) {
            throw new InvalidRequestException("时区不正确");
        }
    }
}
