package com.wudaifinance.dashboard.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(long users, long paidUsers, long openQuestions, long activeReminders, List<Day> days) {

    public record Day(LocalDate date, long registrations, long questions) {
    }
}
