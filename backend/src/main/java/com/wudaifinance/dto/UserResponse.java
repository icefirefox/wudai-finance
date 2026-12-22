package com.wudaifinance.dto;

import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.entity.AppUser;
import com.wudaifinance.model.enums.Plan;
import com.wudaifinance.security.UserAuthorities;

import java.time.Instant;
import java.util.List;

/** 当前用户自己的资料；permissions 供前端隐藏无权使用的功能。 */
public record UserResponse(Long id, String email, String displayName, List<String> roles, List<String> permissions,
                           Plan plan, Instant planExpiresAt, String timeZone, boolean emailVerified, boolean digestOptIn,
                           int taskQuota, long taskCount, long unreadMessages) {

    public static UserResponse from(AppUser u, AppProperties.Quota quota, long tasks, long unread) {
        Instant now = Instant.now();
        return new UserResponse(u.getId(), u.getEmail(), u.getDisplayName(), UserAuthorities.roleCodes(u),
                UserAuthorities.permissionCodes(u), u.effectivePlan(now), u.getPlanExpiresAt(), u.getTimeZone(),
                u.isEmailVerified(), u.isDigestOptIn(), u.taskQuota(quota, now), tasks, unread);
    }
}
