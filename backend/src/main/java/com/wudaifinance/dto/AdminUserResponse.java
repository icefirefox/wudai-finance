package com.wudaifinance.dto;

import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.model.enums.Plan;
import com.wudaifinance.security.UserAuthorities;

import java.time.Instant;
import java.util.List;

public record AdminUserResponse(Long id, String email, String displayName, boolean enabled, List<String> roles,
                                Plan plan, Instant planExpiresAt, int extraTaskQuota, int taskQuota,
                                boolean emailVerified, Instant createdAt) {

    public static AdminUserResponse from(AppUser u, AppProperties.Quota quota) {
        Instant now = Instant.now();
        return new AdminUserResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.isEnabled(), UserAuthorities.roleCodes(u),
                u.effectivePlan(now), u.getPlanExpiresAt(), u.getExtraTaskQuota(), u.taskQuota(quota, now),
                u.isEmailVerified(), u.getCreatedAt());
    }
}
