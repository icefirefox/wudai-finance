package com.wudaifinance.reminder.dto;

import com.wudaifinance.reminder.entity.ReminderTask;
import com.wudaifinance.reminder.model.Schedule;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public record TaskResponse(Long id, String title, String question, Long instrumentId, Schedule.Frequency frequency, LocalTime runTime,
                           Integer dayOfWeek, LocalDate runDate, String timeZone, boolean viaEmail, boolean viaInbox, boolean enabled,
                           Instant nextRunAt, Instant lastRunAt) {

    public static TaskResponse from(ReminderTask t) {
        return new TaskResponse(t.getId(), t.getTitle(), t.getQuestion(), t.getInstrumentId(), t.getFrequency(), t.getRunTime(), t.getDayOfWeek(),
                t.getRunDate(), t.getTimeZone(), t.isViaEmail(), t.isViaInbox(), t.isEnabled(), t.getNextRunAt(), t.getLastRunAt());
    }
}
