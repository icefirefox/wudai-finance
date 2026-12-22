package com.wudaifinance.service;

import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.entity.ReminderTask;
import com.wudaifinance.exception.NotFoundException;
import com.wudaifinance.model.enums.Plan;
import com.wudaifinance.repository.AppUserRepository;
import com.wudaifinance.repository.ReminderTaskRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;

/** 套餐与定时任务额度。 */
@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);

    private final AppUserRepository users;
    private final ReminderTaskRepository tasks;
    private final AppProperties props;
    private final TransactionTemplate tx;

    public PlanService(AppUserRepository users, ReminderTaskRepository tasks, AppProperties props, TransactionTemplate tx) {
        this.users = users;
        this.tasks = tasks;
        this.props = props;
        this.tx = tx;
    }

    /** 调整套餐，并暂停超出新额度的任务（保留最早创建的）。返回被暂停的数量。 */
    public int change(Long userId, Plan plan, Instant expiresAt, int extraQuota) {
        return tx.execute(s -> {
            AppUser user = users.lockById(userId).orElseThrow(() -> new NotFoundException("用户不存在"));
            user.setPlan(plan);
            user.setPlanExpiresAt(plan == Plan.FREE ? null : expiresAt);
            user.setExtraTaskQuota(plan == Plan.FREE ? 0 : extraQuota);
            return pauseSurplus(user);
        });
    }

    private int pauseSurplus(AppUser user) {
        List<ReminderTask> enabled = tasks.findByUserIdAndEnabledTrueOrderByIdAsc(user.getId());
        int quota = user.taskQuota(props.quota(), Instant.now());
        if (enabled.size() <= quota) {
            return 0;
        }
        List<ReminderTask> surplus = enabled.subList(quota, enabled.size());
        surplus.forEach(ReminderTask::pause);
        return surplus.size();
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT20S")
    public void expirePlans() {
        for (Long id : users.findExpired(Instant.now())) {
            log.info("用户 {} 付费到期，暂停 {} 个超额任务", id, change(id, Plan.FREE, null, 0));
        }
    }
}
