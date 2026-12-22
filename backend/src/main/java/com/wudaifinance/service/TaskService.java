package com.wudaifinance.service;

import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.dto.TaskRequest;
import com.wudaifinance.dto.TaskResponse;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.entity.ReminderTask;
import com.wudaifinance.exception.InvalidRequestException;
import com.wudaifinance.exception.NotFoundException;
import com.wudaifinance.exception.QuotaExceededException;
import com.wudaifinance.model.Schedule;
import com.wudaifinance.model.enums.Plan;
import com.wudaifinance.repository.AppUserRepository;
import com.wudaifinance.repository.ReminderTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class TaskService {
    private final ReminderTaskRepository tasks;
    private final AppUserRepository users;
    private final CurrentUserService currentUser;
    private final MarketService market;
    private final AppProperties props;

    public TaskService(ReminderTaskRepository tasks, AppUserRepository users, CurrentUserService currentUser,
                       MarketService market, AppProperties props) {
        this.tasks = tasks;
        this.users = users;
        this.currentUser = currentUser;
        this.market = market;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> list() {
        return tasks.findByUserIdOrderByIdAsc(currentUser.currentUserId()).stream().map(TaskResponse::from).toList();
    }

    /** 暂停的任务也占用额度，否则可以靠反复启停绕过上限。 */
    public TaskResponse create(TaskRequest r) {
        Long userId = currentUser.currentUserId();
        AppUser u = users.lockById(userId).orElseThrow();
        int quota = u.taskQuota(props.quota(), Instant.now());
        if (tasks.countByUserId(userId) >= quota) throw overQuota(u, quota);
        ReminderTask t = new ReminderTask();
        t.setUserId(userId);
        apply(t, r);
        return TaskResponse.from(tasks.save(t));
    }

    public TaskResponse update(Long id, TaskRequest r) {
        Long userId = currentUser.currentUserId();
        users.lockById(userId).orElseThrow();
        ReminderTask t = find(userId, id);
        boolean enabled = t.isEnabled();
        apply(t, r);
        if (!enabled) t.pause();
        return TaskResponse.from(t);
    }

    public void setEnabled(Long id, boolean enabled) {
        Long userId = currentUser.currentUserId();
        AppUser u = users.lockById(userId).orElseThrow();
        ReminderTask t = find(userId, id);
        if (!enabled) {
            t.pause();
            return;
        }
        if (t.isEnabled()) return;
        int quota = u.taskQuota(props.quota(), Instant.now());
        if (tasks.countByUserIdAndEnabledTrue(userId) >= quota) throw overQuota(u, quota);
        schedule(t);
        t.setEnabled(true);
    }

    public void delete(Long id) {
        tasks.delete(find(currentUser.currentUserId(), id));
    }

    private ReminderTask find(Long userId, Long id) {
        return tasks.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("任务不存在"));
    }

    private void apply(ReminderTask t, TaskRequest r) {
        if (!r.viaEmail() && !r.viaInbox()) throw new InvalidRequestException("请至少选择一种接收方式");
        if (r.frequency() == Schedule.Frequency.WEEKLY && r.dayOfWeek() == null) throw new InvalidRequestException("请选择星期");
        if (r.frequency() == Schedule.Frequency.ONCE && r.runDate() == null) throw new InvalidRequestException("请选择日期");
        if (r.instrumentId() != null) market.get(r.instrumentId());
        t.setTitle(r.title().trim());
        t.setQuestion(r.question().trim());
        t.setInstrumentId(r.instrumentId());
        t.setFrequency(r.frequency());
        t.setRunTime(r.runTime());
        t.setDayOfWeek(r.frequency() == Schedule.Frequency.WEEKLY ? r.dayOfWeek() : null);
        t.setRunDate(r.frequency() == Schedule.Frequency.ONCE ? r.runDate() : null);
        t.setTimeZone(AuthService.validZone(r.timeZone()));
        t.setViaEmail(r.viaEmail());
        t.setViaInbox(r.viaInbox());
        schedule(t);
    }

    private static void schedule(ReminderTask t) {
        Instant next = t.schedule().next(Instant.now());
        if (next == null) throw new InvalidRequestException("执行时间已过，请选择未来的时间");
        t.setNextRunAt(next);
    }

    private static QuotaExceededException overQuota(AppUser u, int quota) {
        return new QuotaExceededException(u.effectivePlan(Instant.now()) == Plan.PRO
                ? "已达到当前 " + quota + " 个定时任务的上限" : "免费用户最多 " + quota + " 个定时任务，升级付费后可增加");
    }
}
