package com.wudaifinance.account.config;

import com.wudaifinance.account.service.AdminUserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 首个管理员：先正常注册，再用 WUDAI_BOOTSTRAP_ADMIN 指定该邮箱启动，
 * 启动时授予 ADMIN 角色。可重复执行；未设置时不做任何事。
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AdminUserService adminUserService;
    private final String email;

    public AdminBootstrapRunner(AdminUserService adminUserService,
                                @Value("${wudai.bootstrap-admin:}") String email) {
        this.adminUserService = adminUserService;
        this.email = email;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email == null || email.isBlank()) {
            return;
        }
        if (adminUserService.grantAdmin(email)) {
            log.info("已确保管理员权限： '{}'", email.trim());
        } else {
            log.warn("WUDAI_BOOTSTRAP_ADMIN is set to '{}' but 该用户不存在，请先注册",
                    email.trim());
        }
    }
}
