package com.wudaifinance.account;

import com.wudaifinance.support.ApiTest;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 注册、登录与权限。 */
class AccountApiTest extends ApiTest {

    @Test
    void registrationVerificationAndLogin() throws Exception {
        MAIL.purgeEmailFromAllMailboxes();
        String email = "New." + System.nanoTime() + "@Example.com";
        register(email, "ip-" + email);
        MimeMessage mail = MAIL.getReceivedMessages()[0];
        Matcher link = Pattern.compile("verify\\?token=(\\w+)").matcher(mail.getContent().toString());
        assertThat(link.find()).isTrue();
        String token = login(email.toUpperCase());
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.emailVerified").value(false))
                .andExpect(jsonPath("$.taskQuota").value(10)).andExpect(jsonPath("$.roles", contains("USER")));
        mvc.perform(json(post("/api/auth/verify"), "{\"token\":\"" + link.group(1) + "\"}")).andExpect(status().isNoContent());
        mvc.perform(json(post("/api/auth/verify"), "{\"token\":\"" + link.group(1) + "\"}")).andExpect(status().isBadRequest());
        as(token, get("/api/auth/me")).andExpect(jsonPath("$.emailVerified").value(true));
        mvc.perform(json(post("/api/auth/register"), "{\"email\":\"%s\",\"password\":\"%s\",\"displayName\":\"x\",\"timeZone\":\"UTC\"}"
                .formatted(email, PASSWORD))).andExpect(status().isConflict());
        mvc.perform(json(post("/api/auth/register"), "{\"email\":\"bad\",\"password\":\"short\",\"displayName\":\"\",\"timeZone\":\"UTC\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.email").exists()).andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void loginIsRateLimited() throws Exception {
        String body = "{\"email\":\"nobody%d@example.com\",\"password\":\"wrong-password\"}".formatted(System.nanoTime());
        for (int i = 0; i < 10; i++) mvc.perform(json(post("/api/auth/login"), body)).andExpect(status().isUnauthorized());
        mvc.perform(json(post("/api/auth/login"), body)).andExpect(status().isTooManyRequests());
    }

    @Test
    void permissionsAndStaticPages() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/config")).andExpect(status().isOk());
        String token = user("plain");
        for (String path : List.of("/api/admin/questions", "/api/admin/users", "/api/admin/sources", "/api/admin/roles", "/api/admin/menus", "/api/admin/dashboard", "/api/admin/instruments")) {
            as(token, get(path)).andExpect(status().isForbidden());
        }
        as(token, json(post("/api/admin/broadcasts"), "{\"title\":\"t\",\"body\":\"b\",\"proOnly\":false,\"email\":false}")).andExpect(status().isForbidden());
        // 停用后旧令牌立即失效
        jdbc.update("update app_user set enabled = false where display_name = 'plain'");
        as(token, get("/api/tasks")).andExpect(status().isUnauthorized());
    }

    @Test
    void editorCanWorkButNotManageUsers() throws Exception {
        String admin = admin(), editor = user("editor");
        as(admin, json(put("/api/admin/users/{id}/roles", idOf("editor")), "{\"roleCodes\":[\"USER\",\"EDITOR\"]}")).andExpect(status().isOk());
        as(editor, get("/api/admin/questions")).andExpect(status().isOk());
        as(editor, get("/api/admin/users")).andExpect(status().isForbidden());
    }
}
