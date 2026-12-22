package com.wudaifinance.dashboard.controller;

import com.wudaifinance.account.api.Permissions;
import com.wudaifinance.dashboard.dto.DashboardResponse;
import com.wudaifinance.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "后台：工作台")
@RestController
public class DashboardController {
    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @PreAuthorize("hasAuthority('" + Permissions.DASHBOARD_VIEW + "')")
    @GetMapping("/api/admin/dashboard")
    public DashboardResponse overview() {
        return dashboard.overview();
    }
}
