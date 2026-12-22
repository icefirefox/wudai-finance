package com.wudaifinance.reminder.model;

import java.time.*;
import java.time.temporal.TemporalAdjusters;

/** 按任务自己的时区计算下一次触发时间，夏令时切换由 ZonedDateTime 处理。 */
public record Schedule(Frequency frequency, LocalTime time, Integer dayOfWeek, LocalDate date, ZoneId zone) {
    public enum Frequency { ONCE, DAILY, WEEKDAYS, WEEKLY }

    /** 严格晚于 after 的下一次触发；一次性任务已过期时返回 null。 */
    public Instant next(Instant after) {
        LocalDate day = after.atZone(zone).toLocalDate();
        if (frequency == Frequency.ONCE) {
            Instant at = ZonedDateTime.of(date, time, zone).toInstant();
            return at.isAfter(after) ? at : null;
        }
        if (frequency == Frequency.WEEKLY) day = day.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(dayOfWeek)));
        while (true) {
            Instant at = ZonedDateTime.of(day, time, zone).toInstant();
            boolean weekend = day.getDayOfWeek().getValue() > 5;
            if (at.isAfter(after) && !(frequency == Frequency.WEEKDAYS && weekend)) return at;
            day = day.plusDays(frequency == Frequency.WEEKLY ? 7 : 1);
        }
    }
}
