package com.wudaifinance.reminder.service;

import com.wudaifinance.account.api.Account;
import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.account.api.CurrentUser;
import com.wudaifinance.account.api.Plan;
import com.wudaifinance.account.api.PlanChanged;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.exception.NotFoundException;
import com.wudaifinance.common.exception.QuotaExceededException;
import com.wudaifinance.common.util.TimeZones;
import com.wudaifinance.market.api.Instruments;
import com.wudaifinance.reminder.api.ReminderStats;
import com.wudaifinance.reminder.dto.TaskRequest;
import com.wudaifinance.reminder.dto.TaskResponse;
import com.wudaifinance.reminder.entity.ReminderTask;
import com.wudaifinance.reminder.model.Schedule;
import com.wudaifinance.reminder.repository.ReminderTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class TaskService implements ReminderStats {
    private static final Logger log = LoggerFactory.getLogger(TaskService.class);
    private final ReminderTaskRepository tasks;
    private final Accounts accounts;
    private final CurrentUser currentUser;
    private final Instruments instruments;

    public TaskService(ReminderTaskRepository tasks, Accounts accounts, CurrentUser currentUser, Instruments instruments) {
        this.tasks = tasks;
        this.accounts = accounts;
        this.currentUser = currentUser;
        this.instruments = instruments;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list() {
        return tasks.findByUserIdOrderByIdAsc(currentUser.id()).stream().map(TaskResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long enabled() {
        return tasks.countByEnabledTrue();
    }

    /** 暂停的任务也占用额度，否则可以靠反复启停绕过上限。 */
    public TaskResponse create(TaskRequest r) {
        Long userId = currentUser.id();
        Account u = accounts.lock(userId);
        int quota = u.taskQuota();
        if (tasks.countByUserId(userId) >= quota) throw overQuota(u, quota);
        ReminderTask t = new ReminderTask();
        t.setUserId(userId);
        apply(t, r);
        return TaskResponse.from(tasks.save(t));
    }

    public TaskResponse update(Long id, TaskRequest r) {
        Long userId = currentUser.id();
        accounts.lock(userId);
        ReminderTask t = find(userId, id);
        boolean enabled = t.isEnabled();
        apply(t, r);
        if (!enabled) t.pause();
        return TaskResponse.from(t);
    }

    public void setEnabled(Long id, boolean enabled) {
        Long userId = currentUser.id();
        Account u = accounts.lock(userId);
        ReminderTask t = find(userId, id);
        if (!enabled) {
            t.pause();
            return;
        }
        if (t.isEnabled()) return;
        int quota = u.taskQuota();
        if (tasks.countByUserIdAndEnabledTrue(userId) >= quota) throw overQuota(u, quota);
        schedule(t);
        t.setEnabled(true);
    }

    public void delete(Long id) {
        tasks.delete(find(currentUser.id(), id));
    }

    /** 额度变小时暂停超出的任务，保留最早创建的。与套餐变更在同一事务内执行。 */
    @EventListener
    public void onPlanChanged(PlanChanged event) {
        List<ReminderTask> enabled = tasks.findByUserIdAndEnabledTrueOrderByIdAsc(event.userId());
        if (enabled.size() <= event.taskQuota()) return;
        List<ReminderTask> surplus = enabled.subList(event.taskQuota(), enabled.size());
        surplus.forEach(ReminderTask::pause);
        log.info("用户 {} 额度变为 {}，暂停 {} 个超额任务", event.userId(), event.taskQuota(), surplus.size());
    }

    private ReminderTask find(Long userId, Long id) {
        return tasks.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("任务不存在"));
    }

    private void apply(ReminderTask t, TaskRequest r) {
        if (!r.viaEmail() && !r.viaInbox()) throw new InvalidRequestException("请至少选择一种接收方式");
        if (r.frequency() == Schedule.Frequency.WEEKLY && r.dayOfWeek() == null) throw new InvalidRequestException("请选择星期");
        if (r.frequency() == Schedule.Frequency.ONCE && r.runDate() == null) throw new InvalidRequestException("请选择日期");
        if (r.instrumentId() != null) instruments.require(r.instrumentId());
        t.setTitle(r.title().trim());
        t.setQuestion(r.question().trim());
        t.setInstrumentId(r.instrumentId());
        t.setFrequency(r.frequency());
        t.setRunTime(r.runTime());
        t.setDayOfWeek(r.frequency() == Schedule.Frequency.WEEKLY ? r.dayOfWeek() : null);
        t.setRunDate(r.frequency() == Schedule.Frequency.ONCE ? r.runDate() : null);
        t.setTimeZone(TimeZones.requireValid(r.timeZone()));
        t.setViaEmail(r.viaEmail());
        t.setViaInbox(r.viaInbox());
        schedule(t);
    }

    private static void schedule(ReminderTask t) {
        Instant next = t.schedule().next(Instant.now());
        if (next == null) throw new InvalidRequestException("执行时间已过，请选择未来的时间");
        t.setNextRunAt(next);
    }

    private static QuotaExceededException overQuota(Account u, int quota) {
        return new QuotaExceededException(u.plan() == Plan.PRO
                ? "已达到当前 " + quota + " 个定时任务的上限" : "免费用户最多 " + quota + " 个定时任务，升级付费后可增加");
    }
}
