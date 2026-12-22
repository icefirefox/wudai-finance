package com.wudaifinance.reminder.entity;

import com.wudaifinance.reminder.model.Schedule;
import jakarta.persistence.*;

import java.time.*;

@Entity
public class ReminderTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long instrumentId;
    private String title;
    private String question;
    @Enumerated(EnumType.STRING)
    private Schedule.Frequency frequency;
    private LocalTime runTime;
    private Integer dayOfWeek;
    private LocalDate runDate;
    private String timeZone;
    private boolean viaEmail;
    private boolean viaInbox = true;
    private boolean enabled = true;
    private Instant nextRunAt;
    private Instant lastRunAt;
    private Instant createdAt = Instant.now();

    public Schedule schedule() {
        return new Schedule(frequency, runTime, dayOfWeek, runDate, ZoneId.of(timeZone));
    }

    public void pause() {
        enabled = false;
        nextRunAt = null;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getInstrumentId() {
        return instrumentId;
    }

    public void setInstrumentId(Long instrumentId) {
        this.instrumentId = instrumentId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public Schedule.Frequency getFrequency() {
        return frequency;
    }

    public void setFrequency(Schedule.Frequency frequency) {
        this.frequency = frequency;
    }

    public LocalTime getRunTime() {
        return runTime;
    }

    public void setRunTime(LocalTime runTime) {
        this.runTime = runTime;
    }

    public Integer getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(Integer dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalDate getRunDate() {
        return runDate;
    }

    public void setRunDate(LocalDate runDate) {
        this.runDate = runDate;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public boolean isViaEmail() {
        return viaEmail;
    }

    public void setViaEmail(boolean viaEmail) {
        this.viaEmail = viaEmail;
    }

    public boolean isViaInbox() {
        return viaInbox;
    }

    public void setViaInbox(boolean viaInbox) {
        this.viaInbox = viaInbox;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Instant getNextRunAt() {
        return nextRunAt;
    }

    public void setNextRunAt(Instant nextRunAt) {
        this.nextRunAt = nextRunAt;
    }

    public Instant getLastRunAt() {
        return lastRunAt;
    }

    public void setLastRunAt(Instant lastRunAt) {
        this.lastRunAt = lastRunAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
