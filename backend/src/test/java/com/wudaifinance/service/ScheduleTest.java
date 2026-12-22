package com.wudaifinance.service;

import com.wudaifinance.model.Schedule;
import com.wudaifinance.model.Schedule.Frequency;
import org.junit.jupiter.api.Test;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThat;

class ScheduleTest {

    private static final ZoneId AUCKLAND = ZoneId.of("Pacific/Auckland");

    private static Instant at(String local, ZoneId zone) {
        return LocalDateTime.parse(local).atZone(zone).toInstant();
    }

    @Test
    void dailyIsStrictlyAfter() {
        Schedule s = new Schedule(Frequency.DAILY, LocalTime.of(9, 0), null, null, AUCKLAND);
        assertThat(s.next(at("2026-12-23T08:59", AUCKLAND))).isEqualTo(at("2026-12-23T09:00", AUCKLAND));
        assertThat(s.next(at("2026-12-23T09:00", AUCKLAND))).isEqualTo(at("2026-12-24T09:00", AUCKLAND));
    }

    @Test
    void keepsLocalTimeAcrossDaylightSaving() {
        Schedule s = new Schedule(Frequency.DAILY, LocalTime.of(9, 0), null, null, AUCKLAND);
        Instant before = at("2026-09-26T09:00", AUCKLAND), after = s.next(before);
        assertThat(after.atZone(AUCKLAND).toLocalTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(Duration.between(before, after)).isEqualTo(Duration.ofHours(23));
    }

    @Test
    void weekdaysSkipWeekend() {
        Schedule s = new Schedule(Frequency.WEEKDAYS, LocalTime.of(9, 0), null, null, AUCKLAND);
        // 2026-12-25 是周五
        assertThat(s.next(at("2026-12-25T10:00", AUCKLAND))).isEqualTo(at("2026-12-28T09:00", AUCKLAND));
    }

    @Test
    void weekly() {
        Schedule s = new Schedule(Frequency.WEEKLY, LocalTime.of(9, 0), 3, null, AUCKLAND);
        assertThat(s.next(at("2026-12-23T08:00", AUCKLAND))).isEqualTo(at("2026-12-23T09:00", AUCKLAND));
        assertThat(s.next(at("2026-12-23T10:00", AUCKLAND))).isEqualTo(at("2026-12-30T09:00", AUCKLAND));
    }

    @Test
    void onceExpires() {
        Schedule s = new Schedule(Frequency.ONCE, LocalTime.of(9, 0), null, LocalDate.of(2026, 12, 24), AUCKLAND);
        assertThat(s.next(at("2026-12-23T10:00", AUCKLAND))).isEqualTo(at("2026-12-24T09:00", AUCKLAND));
        assertThat(s.next(at("2026-12-24T09:00", AUCKLAND))).isNull();
    }
}
