package com.wudaifinance.dashboard.service;

import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.account.api.CurrentUser;
import com.wudaifinance.dashboard.dto.DashboardResponse;
import com.wudaifinance.question.api.QuestionStats;
import com.wudaifinance.reminder.api.ReminderStats;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@Service
public class DashboardService {
    private static final int DAYS = 30;

    private final Accounts accounts;
    private final CurrentUser currentUser;
    private final QuestionStats questions;
    private final ReminderStats reminders;

    public DashboardService(Accounts accounts, CurrentUser currentUser, QuestionStats questions, ReminderStats reminders) {
        this.accounts = accounts;
        this.currentUser = currentUser;
        this.questions = questions;
        this.reminders = reminders;
    }

    /** 最近 30 天（含今天）按当前用户的时区分日。 */
    public DashboardResponse overview() {
        ZoneId zone = ZoneId.of(accounts.get(currentUser.id()).timeZone());
        LocalDate since = LocalDate.now(zone).minusDays(DAYS - 1);
        Map<LocalDate, Long> registered = accounts.registrationsPerDay(since, zone), asked = questions.askedPerDay(since, zone);
        List<DashboardResponse.Day> days = since.datesUntil(since.plusDays(DAYS))
                .map(d -> new DashboardResponse.Day(d, registered.getOrDefault(d, 0L), asked.getOrDefault(d, 0L))).toList();
        Accounts.Totals totals = accounts.totals();
        return new DashboardResponse(totals.users(), totals.paidUsers(), questions.open(), reminders.enabled(), days);
    }
}
