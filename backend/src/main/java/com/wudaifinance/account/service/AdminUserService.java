package com.wudaifinance.account.service;

import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.account.dto.AdminUserResponse;
import com.wudaifinance.account.dto.UpdatePlanRequest;
import com.wudaifinance.account.entity.Action;
import com.wudaifinance.account.entity.AppUser;
import com.wudaifinance.account.entity.Role;
import com.wudaifinance.account.repository.AppUserRepository;
import com.wudaifinance.account.repository.RoleRepository;
import com.wudaifinance.account.security.Roles;
import com.wudaifinance.account.security.UserAuthorities;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

@Service
public class AdminUserService {

    private static final Logger audit = LoggerFactory.getLogger("com.wudaifinance.audit");

    private final AppUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final CurrentUserService currentUserService;
    private final PlanService planService;
    private final PlanQuota quota;

    public AdminUserService(AppUserRepository userRepository, RoleRepository roleRepository,
                            CurrentUserService currentUserService, PlanService planService,
                            PlanQuota quota) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.currentUserService = currentUserService;
        this.planService = planService;
        this.quota = quota;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> list(String email, Pageable pageable) {
        return userRepository.findByEmailContaining(AuthService.normalizeEmail(email), pageable).map(this::view);
    }

    @Transactional
    public AdminUserResponse updateRoles(Long userId, List<String> roleCodes) {
        AppUser user = findUser(userId);
        Set<Role> newRoles = resolveRoles(roleCodes);
        // 被增减的角色所含操作必须是自己也拥有的，防止越级授权
        currentUserService.requireHolds(Stream.concat(user.getRoles().stream(), newRoles.stream())
                .filter(role -> !(user.getRoles().contains(role) && newRoles.contains(role)))
                .flatMap(role -> role.getActions().stream()).map(Action::getCode).toList());
        boolean losesAdmin = user.hasRole(Roles.ADMIN)
                && newRoles.stream().noneMatch(role -> role.getCode().equals(Roles.ADMIN));
        if (losesAdmin && user.isEnabled() && isLastEnabledAdmin()) {
            throw new ConflictException("不能移除最后一个可用管理员的 ADMIN 角色");
        }
        List<String> before = UserAuthorities.roleCodes(user);
        user.replaceRoles(newRoles);
        List<String> after = UserAuthorities.roleCodes(user);
        audit.info("action=user.roles.update actor={} target={} before={} after={}",
                currentUserService.id(), userId, before, after);
        return view(user);
    }

    /** 调整套餐。目前由管理员手动开通，接入支付后由支付回调调用 PlanService。 */
    @Transactional
    public AdminUserResponse updatePlan(Long userId, UpdatePlanRequest request) {
        planService.change(userId, request.plan(), request.expiresAt(), request.extraTaskQuota());
        audit.info("action=user.plan.update actor={} target={} plan={} expiresAt={} extra={}",
                currentUserService.id(), userId, request.plan(), request.expiresAt(), request.extraTaskQuota());
        return view(findUser(userId));
    }

    private AdminUserResponse view(AppUser user) {
        return AdminUserResponse.from(user, quota);
    }

    @Transactional
    public AdminUserResponse setEnabled(Long userId, boolean enabled) {
        AppUser user = findUser(userId);
        // 不能停用或恢复权限比自己多的人
        currentUserService.requireHolds(UserAuthorities.permissionCodes(user));
        if (!enabled) {
            if (user.getId().equals(currentUserService.id())) {
                throw new ConflictException("不能停用自己的账号");
            }
            if (user.isEnabled() && user.hasRole(Roles.ADMIN) && isLastEnabledAdmin()) {
                throw new ConflictException("不能停用最后一个可用的管理员");
            }
        }
        boolean before = user.isEnabled();
        user.setEnabled(enabled);
        audit.info("action=user.enabled.update actor={} target={} before={} after={}",
                currentUserService.id(), userId, before, enabled);
        return view(user);
    }

    /**
     * Grants ADMIN to an existing user; used to bootstrap the first administrator at startup.
     * Idempotent. Returns false if the user does not exist.
     */
    @Transactional
    public boolean grantAdmin(String email) {
        AppUser user = userRepository.findByEmail(AuthService.normalizeEmail(email)).orElse(null);
        if (user == null) {
            return false;
        }
        if (!user.hasRole(Roles.ADMIN)) {
            Role admin = roleRepository.findByCode(Roles.ADMIN)
                    .orElseThrow(() -> new IllegalStateException("Built-in role ADMIN is missing"));
            user.getRoles().add(admin);
            audit.info("action=user.roles.bootstrap-admin target={}", user.getId());
        }
        return true;
    }

    private AppUser findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("用户不存在：" + userId));
    }

    private boolean isLastEnabledAdmin() {
        return userRepository.countByRolesCodeAndEnabledTrue(Roles.ADMIN) <= 1;
    }

    private Set<Role> resolveRoles(List<String> roleCodes) {
        Set<String> wanted = new TreeSet<>(roleCodes);
        List<Role> found = roleRepository.findByCodeIn(wanted);
        if (found.size() != wanted.size()) {
            Set<String> unknown = new TreeSet<>(wanted);
            found.forEach(role -> unknown.remove(role.getCode()));
            throw new InvalidRequestException("未知的角色：" + unknown);
        }
        return new HashSet<>(found);
    }
}
