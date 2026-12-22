package com.wudaifinance.dashboard;

import com.wudaifinance.support.ApiTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 工作台统计，以及后台页面入口。 */
class DashboardApiTest extends ApiTest {

    @Test
    void countsUsersAndQuestions() throws Exception {
        String admin = admin(), user = user("asker");
        jdbc.update("update app_user set plan = 'PRO', plan_expires_at = now() - interval '1 day' where display_name = 'admin'");
        jdbc.update("update app_user set plan = 'PRO', created_at = now() - interval '60 days' where display_name = 'asker'");
        as(user, json(post("/api/questions"), "{\"content\":\"问题\"}")).andExpect(status().isCreated());
        // 已到期的不算付费；60 天前注册的不在近 30 天内
        as(admin, get("/api/admin/dashboard")).andExpect(jsonPath("$.users").value(2)).andExpect(jsonPath("$.paidUsers").value(1))
                .andExpect(jsonPath("$.openQuestions").value(1)).andExpect(jsonPath("$.days", hasSize(30)))
                .andExpect(jsonPath("$.days[29].registrations").value(1)).andExpect(jsonPath("$.days[29].questions").value(1));
    }

    @Test
    void adminPagesAreServedByTheSinglePageApp() throws Exception {
        for (String path : new String[]{"/admin", "/admin/", "/admin/users"}) {
            mvc.perform(get(path)).andExpect(status().isOk()).andExpect(forwardedUrl("/admin/index.html"));
        }
    }
}
