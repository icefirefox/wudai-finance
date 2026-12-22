package com.wudaifinance.system.controller;

import com.wudaifinance.account.api.PlanQuota;
import com.wudaifinance.ai.api.AiGenerator;
import com.wudaifinance.common.config.AppProperties;
import com.wudaifinance.mail.api.Mailer;
import com.wudaifinance.system.dto.ConfigResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "公开配置")
@RestController
public class ConfigController {
    private final AppProperties props;
    private final PlanQuota quota;
    private final AiGenerator ai;
    private final Mailer mailer;

    public ConfigController(AppProperties props, PlanQuota quota, AiGenerator ai, Mailer mailer) {
        this.props = props;
        this.quota = quota;
        this.ai = ai;
        this.mailer = mailer;
    }

    @SecurityRequirements
    @GetMapping("/api/config")
    public ConfigResponse config() {
        return new ConfigResponse(props.demoData(), ai.enabled(), mailer.enabled(), quota.freeTasks(), quota.proTasks());
    }
}
