package com.wudaifinance.account.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.account.dto.CreateRoleRequest;
import com.wudaifinance.account.dto.RoleResponse;
import com.wudaifinance.account.dto.UpdateRoleRequest;
import com.wudaifinance.account.service.RoleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "后台：角色", description = "角色关联菜单下的操作")
@RestController
@RequestMapping("/api/admin")
public class AdminRoleController {

    private final RoleService roleService;

    public AdminRoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @PreAuthorize("hasAuthority('" + Permissions.ROLE_READ + "')")
    @GetMapping("/roles")
    public List<RoleResponse> listRoles() {
        return roleService.listRoles();
    }

    @PreAuthorize("hasAuthority('" + Permissions.ROLE_MANAGE + "')")
    @PostMapping("/roles")
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResponse create(@Valid @RequestBody CreateRoleRequest request) {
        return roleService.create(request);
    }

    @PreAuthorize("hasAuthority('" + Permissions.ROLE_MANAGE + "')")
    @PutMapping("/roles/{code}")
    public RoleResponse update(@PathVariable String code, @Valid @RequestBody UpdateRoleRequest request) {
        return roleService.update(code, request);
    }

    @PreAuthorize("hasAuthority('" + Permissions.ROLE_MANAGE + "')")
    @DeleteMapping("/roles/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String code) {
        roleService.delete(code);
    }
}
