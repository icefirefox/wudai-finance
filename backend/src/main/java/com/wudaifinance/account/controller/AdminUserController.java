package com.wudaifinance.account.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.account.dto.AdminUserResponse;
import com.wudaifinance.account.dto.UpdatePlanRequest;
import com.wudaifinance.account.dto.UpdateUserEnabledRequest;
import com.wudaifinance.account.dto.UpdateUserRolesRequest;
import com.wudaifinance.account.service.AdminUserService;
import com.wudaifinance.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin: users", description = "User accounts, role assignment and enabling/disabling")
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @PreAuthorize("hasAuthority('" + Permissions.USER_READ + "')")
    @GetMapping
    public PageResponse<AdminUserResponse> list(@RequestParam(defaultValue = "") String email,
                                                @ParameterObject @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return PageResponse.from(adminUserService.list(email, pageable));
    }

    @PreAuthorize("hasAuthority('" + Permissions.USER_MANAGE + "')")
    @PutMapping("/{id}/roles")
    public AdminUserResponse updateRoles(@PathVariable Long id, @Valid @RequestBody UpdateUserRolesRequest request) {
        return adminUserService.updateRoles(id, request.roleCodes());
    }

    @PreAuthorize("hasAuthority('" + Permissions.USER_MANAGE + "')")
    @PutMapping("/{id}/enabled")
    public AdminUserResponse setEnabled(@PathVariable Long id, @Valid @RequestBody UpdateUserEnabledRequest request) {
        return adminUserService.setEnabled(id, request.enabled());
    }

    @PreAuthorize("hasAuthority('" + Permissions.USER_MANAGE + "')")
    @PutMapping("/{id}/plan")
    public AdminUserResponse updatePlan(@PathVariable Long id, @Valid @RequestBody UpdatePlanRequest request) {
        return adminUserService.updatePlan(id, request);
    }
}
