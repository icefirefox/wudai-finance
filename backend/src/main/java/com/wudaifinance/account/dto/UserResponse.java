package com.wudaifinance.account.dto;

import com.wudaifinance.account.api.Plan;
import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.security.UserAuthorities;
import java.time.Instant;
import java.util.List;

/** 当前用户自己的资料；permissions 供前端隐藏无权使用的按钮，menus 与 adminMenus 是用户端和后台的导航。 */
public record UserResponse(Long id, String email, String displayName, List<String> roles, List<String> permissions,
                           Plan plan, Instant planExpiresAt, String timeZone, boolean emailVerified, boolean digestOptIn,
                           int taskQuota, List<MenuItem> menus, List<MenuItem> adminMenus) {

    public static UserResponse from(AppUser u, PlanQuota quota, List<MenuItem> menus, List<MenuItem> adminMenus) {
        Instant now = Instant.now();
        return new UserResponse(u.getId(), u.getEmail(), u.getDisplayName(), UserAuthorities.roleCodes(u),
                UserAuthorities.permissionCodes(u), u.effectivePlan(now), u.getPlanExpiresAt(), u.getTimeZone(),
                u.isEmailVerified(), u.isDigestOptIn(), u.taskQuota(quota, now), menus, adminMenus);
    }
}
