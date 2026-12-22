package com.wudaifinance.account.service;

import com.wudaifinance.account.api.Plan;
import com.wudaifinance.account.api.PlanChanged;
import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.repository.AppUserRepository;
import com.wudaifinance.common.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

/** 套餐变更与到期处理。 */
@Service
public class PlanService {

    private static final Logger log = LoggerFactory.getLogger(PlanService.class);

    private final AppUserRepository users;
    private final PlanQuota quota;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate tx;

    public PlanService(AppUserRepository users, PlanQuota quota, ApplicationEventPublisher events, TransactionTemplate tx) {
        this.users = users;
        this.quota = quota;
        this.events = events;
        this.tx = tx;
    }

    /** 调整套餐，并通知其他模块按新额度处理。 */
    public void change(Long userId, Plan plan, Instant expiresAt, int extraQuota) {
        tx.executeWithoutResult(s -> {
            AppUser user = users.lockById(userId).orElseThrow(() -> new NotFoundException("用户不存在"));
            user.setPlan(plan);
            user.setPlanExpiresAt(plan == Plan.FREE ? null : expiresAt);
            user.setExtraTaskQuota(plan == Plan.FREE ? 0 : extraQuota);
            events.publishEvent(new PlanChanged(userId, user.taskQuota(quota, Instant.now())));
        });
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT20S")
    public void expirePlans() {
        for (Long id : users.findExpired(Instant.now())) {
            change(id, Plan.FREE, null, 0);
            log.info("用户 {} 付费到期", id);
        }
    }
}
