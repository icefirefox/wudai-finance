package com.wudaifinance.account.service;

import com.wudaifinance.account.dto.CreateRoleRequest;
import com.wudaifinance.account.dto.PermissionResponse;
import com.wudaifinance.account.dto.RoleResponse;
import com.wudaifinance.account.dto.UpdateRoleRequest;
import com.wudaifinance.account.entity.Permission;
import com.wudaifinance.account.entity.Role;
import com.wudaifinance.account.repository.AppUserRepository;
import com.wudaifinance.account.repository.PermissionRepository;
import com.wudaifinance.account.repository.RoleRepository;
import com.wudaifinance.account.security.Roles;
import com.wudaifinance.common.exception.ConflictException;
import com.wudaifinance.common.exception.InvalidRequestException;
import com.wudaifinance.common.exception.NotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class RoleService {

    private static final Logger audit = LoggerFactory.getLogger("com.wudaifinance.audit");

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AppUserRepository userRepository;
    private final CurrentUserService currentUserService;

    public RoleService(RoleRepository roleRepository, PermissionRepository permissionRepository,
                       AppUserRepository userRepository, CurrentUserService currentUserService) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listRoles() {
        return roleRepository.findAllByOrderByCodeAsc().stream().map(RoleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return permissionRepository.findAllByOrderByCodeAsc().stream().map(PermissionResponse::from).toList();
    }

    @Transactional
    public RoleResponse create(CreateRoleRequest request) {
        if (roleRepository.existsByCode(request.code())) {
            throw new ConflictException("角色已存在：" + request.code());
        }
        Role role = new Role(request.code(), request.name().trim(), blankToNull(request.description()));
        role.replacePermissions(resolvePermissions(request.permissions()));
        RoleResponse response = RoleResponse.from(roleRepository.saveAndFlush(role));
        audit.info("action=role.create actor={} role={} permissions={}",
                currentUserService.id(), response.code(), response.permissions());
        return response;
    }

    @Transactional
    public RoleResponse update(String code, UpdateRoleRequest request) {
        Role role = findRole(code);
        Set<Permission> permissions = resolvePermissions(request.permissions());
        if (Roles.ADMIN.equals(role.getCode()) && !permissions.equals(role.getPermissions())) {
            // Otherwise an admin could lock everyone out of user/role management.
            throw new ConflictException("ADMIN 角色的权限不可修改");
        }
        List<String> before = RoleResponse.from(role).permissions();
        role.setName(request.name().trim());
        role.setDescription(blankToNull(request.description()));
        role.replacePermissions(permissions);
        RoleResponse response = RoleResponse.from(role);
        audit.info("action=role.update actor={} role={} before={} after={}",
                currentUserService.id(), code, before, response.permissions());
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
        roleRepository.delete(role);
        audit.info("action=role.delete actor={} role={}", currentUserService.id(), code);
    }

    private Role findRole(String code) {
        return roleRepository.findByCode(code)
                .orElseThrow(() -> new NotFoundException("角色不存在：" + code));
    }

    private Set<Permission> resolvePermissions(List<String> codes) {
        Set<String> wanted = new TreeSet<>(codes);
        List<Permission> found = permissionRepository.findByCodeIn(wanted);
        if (found.size() != wanted.size()) {
            Set<String> unknown = new TreeSet<>(wanted);
            found.forEach(permission -> unknown.remove(permission.getCode()));
            throw new InvalidRequestException("未知的权限：" + unknown);
        }
        return new HashSet<>(found);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
