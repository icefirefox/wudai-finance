package com.wudaifinance.account.service;

import com.wudaifinance.account.api.Account;
import com.wudaifinance.account.api.Accounts;
import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.repository.AppUserRepository;
import com.wudaifinance.common.exception.NotFoundException;
import com.wudaifinance.common.util.TimeZones;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AccountService implements Accounts {

    private final AppUserRepository users;
    private final PlanQuota quota;

    public AccountService(AppUserRepository users, PlanQuota quota) {
        this.users = users;
        this.quota = quota;
    }

    @Override
    public Account get(Long id) {
        return view(users.findById(id).orElseThrow(() -> new NotFoundException("用户不存在")));
    }

    @Override
    public Map<Long, Account> findAll(Collection<Long> ids) {
        return users.findAllById(ids).stream().map(this::view).collect(Collectors.toMap(Account::id, Function.identity()));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Account lock(Long id) {
        return view(users.lockById(id).orElseThrow(() -> new NotFoundException("用户不存在")));
    }

    @Override
    public List<BroadcastTarget> broadcastTargets(boolean proOnly) {
        return users.findBroadcastTargets(proOnly, Instant.now());
    }

    @Override
    public Totals totals() {
        return new Totals(users.count(), users.countPaid(Instant.now()));
    }

    @Override
    public Map<LocalDate, Long> registrationsPerDay(LocalDate since, ZoneId zone) {
        return TimeZones.countPerDay(users.findCreatedSince(since.atStartOfDay(zone).toInstant()), zone);
    }

    private Account view(AppUser u) {
        Instant now = Instant.now();
        return new Account(u.getId(), u.getEmail(), u.getDisplayName(), u.isEmailVerified(), u.isDigestOptIn(),
                u.getUnsubscribeToken(), u.getTimeZone(), u.effectivePlan(now), u.taskQuota(quota, now));
    }
}
