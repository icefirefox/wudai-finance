package com.wudaifinance.account.service;

import com.wudaifinance.account.dto.CreateRoleRequest;
import com.wudaifinance.account.dto.RoleResponse;
import com.wudaifinance.account.dto.UpdateRoleRequest;
import com.wudaifinance.account.entity.Action;
import com.wudaifinance.account.entity.Role;
import com.wudaifinance.account.repository.ActionRepository;
import com.wudaifinance.account.repository.AppUserRepository;
import com.wudaifinance.account.repository.RoleRepository;
import com.wudaifinance.account.security.Roles;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class RoleService {

    private static final Logger audit = LoggerFactory.getLogger("com.wudaifinance.audit");

    private final RoleRepository roleRepository;
    private final ActionRepository actionRepository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;

    public RoleService(RoleRepository roleRepository, ActionRepository actionRepository,
                       AppUserRepository userRepository, CurrentUserService currentUserService) {
        this.roleRepository = roleRepository;
        this.actionRepository = actionRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAllByOrderByCodeAsc().stream().map(RoleResponse::from).toList();
    }

    @Transactional
    public RoleResponse create(CreateRoleRequest request) {
        if (roleRepository.existsByCode(request.code())) {
            throw new ConflictException("角色已存在：" + request.code());
        }
        currentUserService.requireHolds(request.actions());
        Role role = new Role(request.code(), request.name().trim(), blankToNull(request.description()));
        role.replaceActions(resolveActions(request.actions()));
        RoleResponse response = RoleResponse.from(roleRepository.saveAndFlush(role));
        audit.info("action=role.create actor={} role={} actions={}",
                currentUserService.id(), response.code(), response.actions());
        return response;
    }

    @Transactional
    public RoleResponse update(String code, UpdateRoleRequest request) {
        Role role = findRole(code);
        Set<Action> actions = resolveActions(request.actions());
        if (Roles.ADMIN.equals(role.getCode()) && !actions.equals(role.getActions())) {
            // Otherwise an admin could lock everyone out of user/role management.
            throw new ConflictException("ADMIN 角色始终拥有全部操作，不可修改");
        }
        List<String> before = RoleResponse.from(role).actions();
        // 只能增减自己也拥有的操作，防止借修改角色给自己提权
        currentUserService.requireHolds(difference(before, request.actions()));
        role.setName(request.name().trim());
        role.setDescription(blankToNull(request.description()));
        role.replaceActions(actions);
        RoleResponse response = RoleResponse.from(role);
        audit.info("action=role.update actor={} role={} before={} after={}",
                currentUserService.id(), code, before, response.actions());
        return response;
    }

    @Transactional
    public void delete(String code) {
        Role role = findRole(code);
        if (role.isBuiltin()) {
            throw new ConflictException("内置角色不能删除：" + code);
        }
        if (userRepository.existsByRolesCode(code)) {
            throw new ConflictException("仍有用户使用该角色：" + code);
        }
        currentUserService.requireHolds(RoleResponse.from(role).actions());
        roleRepository.delete(role);
        audit.info("action=role.delete actor={} role={}", currentUserService.id(), code);
    }

    /** 只出现在其中一边的元素。 */
    static Set<String> difference(Collection<String> a, Collection<String> b) {
        Set<String> out = new TreeSet<>(a);
        out.addAll(b);
        out.removeIf(x -> a.contains(x) && b.contains(x));
        return out;
    }

    private Role findRole(String code) {
        return roleRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException("角色不存在：" + code));
    }

    private Set<Action> resolveActions(List<String> codes) {
        Set<String> wanted = new TreeSet<>(codes);
        List<Action> found = actionRepository.findByCodeIn(wanted);
        if (found.size() != wanted.size()) {
            Set<String> unknown = new TreeSet<>(wanted);
            found.forEach(action -> unknown.remove(action.getCode()));
            throw new InvalidRequestException("未知的操作：" + unknown);
        }
        return new HashSet<>(found);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
