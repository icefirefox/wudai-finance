package com.wudaifinance.entity;

import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.model.enums.Plan;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "app_user")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;

    private String passwordHash;

    private String displayName;

    /** 停用后立即失效，未过期的令牌也会被拒绝。 */
    private boolean enabled = true;

    @ManyToMany
    @JoinTable(name = "app_user_role",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    @Enumerated(EnumType.STRING)
    private Plan plan = Plan.FREE;

    private Instant planExpiresAt;

    private int extraTaskQuota;

    private String timeZone;

    private boolean emailVerified;

    private boolean digestOptIn;

    private String unsubscribeToken;

    private Instant createdAt = Instant.now();

    public boolean hasRole(String roleCode) {
        return roles.stream().anyMatch(role -> role.getCode().equals(roleCode));
    }

    public void replaceRoles(Set<Role> newRoles) {
        roles.clear();
        roles.addAll(newRoles);
    }

    /** 付费到期后按免费用户处理，不必等后台任务改库。 */
    public Plan effectivePlan(Instant now) {
        return plan == Plan.PRO && (planExpiresAt == null || planExpiresAt.isAfter(now)) ? Plan.PRO : Plan.FREE;
    }

    /** 单独加购的额度跟随付费状态，到期后不再生效。 */
    public int taskQuota(AppProperties.Quota quota, Instant now) {
        return effectivePlan(now) == Plan.PRO ? quota.proTasks() + extraTaskQuota : quota.freeTasks();
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Set<Role> getRoles() {
        return roles;
    }

    public Plan getPlan() {
        return plan;
    }

    public void setPlan(Plan plan) {
        this.plan = plan;
    }

    public Instant getPlanExpiresAt() {
        return planExpiresAt;
    }

    public void setPlanExpiresAt(Instant planExpiresAt) {
        this.planExpiresAt = planExpiresAt;
    }

    public int getExtraTaskQuota() {
        return extraTaskQuota;
    }

    public void setExtraTaskQuota(int extraTaskQuota) {
        this.extraTaskQuota = extraTaskQuota;
    }

    public String getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public void setEmailVerified(boolean emailVerified) {
        this.emailVerified = emailVerified;
    }

    public boolean isDigestOptIn() {
        return digestOptIn;
    }

    public void setDigestOptIn(boolean digestOptIn) {
        this.digestOptIn = digestOptIn;
    }

    public String getUnsubscribeToken() {
        return unsubscribeToken;
    }

    public void setUnsubscribeToken(String unsubscribeToken) {
        this.unsubscribeToken = unsubscribeToken;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
