package com.wudaifinance.account.dto;

import com.wudaifinance.account.api.Plan;
import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.security.UserAuthorities;
import java.time.Instant;
import java.util.List;

public record AdminUserResponse(Long id, String email, String displayName, boolean enabled, List<String> roles,
                                Plan plan, Instant planExpiresAt, int extraTaskQuota, int taskQuota,
                                boolean emailVerified, Instant createdAt) {

    public static AdminUserResponse from(AppUser u, PlanQuota quota) {
        Instant now = Instant.now();
        return new AdminUserResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.isEnabled(), UserAuthorities.roleCodes(u),
                u.effectivePlan(now), u.getPlanExpiresAt(), u.getExtraTaskQuota(), u.taskQuota(quota, now),
                u.isEmailVerified(), u.getCreatedAt());
    }
}
