package com.wudaifinance.controller;

import com.wudaifinance.client.mail.Mailer;
import com.wudaifinance.config.properties.AppProperties;
import com.wudaifinance.dto.ConfigResponse;
import com.wudaifinance.service.AiService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "公开配置")
@RestController
public class ConfigController {
    private final AppProperties props;
    private final AiService ai;
    private final Mailer mailer;

    public ConfigController(AppProperties props, AiService ai, Mailer mailer) {
        this.props = props;
        this.ai = ai;
        this.mailer = mailer;
    }

    @SecurityRequirements
    @GetMapping("/api/config")
    public ConfigResponse config() {
        return new ConfigResponse(props.demoData(), ai.enabled(), mailer.enabled(), props.quota().freeTasks(), props.quota().proTasks());
    }
}
