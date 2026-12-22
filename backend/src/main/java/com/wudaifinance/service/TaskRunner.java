package com.wudaifinance.service;

import com.wudaifinance.entity.Message;
import com.wudaifinance.entity.ReminderTask;
import com.wudaifinance.repository.AppUserRepository;
import com.wudaifinance.repository.ReminderTaskRepository;
import com.wudaifinance.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * 定时任务分两步：先把到期任务登记为 task_run，再逐条生成内容并投递。
 * 两步都用 skip locked 领取，多实例同时运行也不会重复执行；停机期间错过的多次触发只补一次。
 */
@Service
public class TaskRunner {
    private static final Logger log = LoggerFactory.getLogger(TaskRunner.class);
    private static final int MAX_ATTEMPTS = 3;

    private final ReminderTaskRepository tasks;
    private final AppUserRepository users;
    private final ResearchService research;
    private final MessageService messages;
    private final JdbcClient jdbc;
    private final TransactionTemplate tx;

    public TaskRunner(ReminderTaskRepository tasks, AppUserRepository users, ResearchService research,
                      MessageService messages, JdbcClient jdbc, TransactionTemplate tx) {
        this.tasks = tasks;
        this.users = users;
        this.research = research;
        this.messages = messages;
        this.jdbc = jdbc;
        this.tx = tx;
    }

    private record Run(long id, long taskId, int attempts) {}

    @Scheduled(fixedDelayString = "PT15S", initialDelayString = "PT15S")
    public void tick() {
        enqueueDue();
        List<Run> batch;
        while (!(batch = claimRuns()).isEmpty()) batch.forEach(this::execute);
    }

    private void enqueueDue() {
        tx.executeWithoutResult(s -> {
            for (ReminderTask t : tasks.claimDue()) {
                jdbc.sql("insert into task_run (task_id, scheduled_at) values (?, ?) on conflict do nothing")
                        .params(t.getId(), Timestamp.from(t.getNextRunAt())).update();
                Instant now = Instant.now(), next = t.schedule().next(now);
                t.setLastRunAt(now);
                if (next == null) t.pause();
                else t.setNextRunAt(next);
            }
        });
    }

    private List<Run> claimRuns() {
        return tx.execute(s -> jdbc.sql("""
                update task_run set attempts = attempts + 1, locked_until = now() + interval '10 minutes'
                where id in (select id from task_run where status = 'PENDING' and (locked_until is null or locked_until < now())
                             order by scheduled_at limit 5 for update skip locked)
                returning id, task_id, attempts""").query(Run.class).list());
    }

    private void execute(Run run) {
        try {
            ReminderTask t = tasks.findById(run.taskId()).orElse(null);
            if (t == null) return; // 任务已删除，task_run 随之级联删除
            String body = "你关心的问题：" + t.getQuestion() + "\n\n" + research.answer(t.getQuestion(), t.getInstrumentId());
            tx.executeWithoutResult(s -> {
                int updated = jdbc.sql("update task_run set status = 'DONE', error = null where id = ? and status = 'PENDING'").param(run.id()).update();
                if (updated == 1) {
                    messages.deliver(users.findById(t.getUserId()).orElseThrow(), Message.Kind.REMINDER, t.getTitle(), body, t.isViaInbox(), t.isViaEmail());
                }
            });
        } catch (RuntimeException e) {
            log.warn("定时任务 {} 执行失败", run.taskId(), e);
            // 未到上限时保留锁，10 分钟后重试
            jdbc.sql("update task_run set status = ?, error = ? where id = ?")
                    .params(run.attempts() >= MAX_ATTEMPTS ? "FAILED" : "PENDING", Texts.errorOf(e), run.id()).update();
        }
    }
}
