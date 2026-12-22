package com.wudaifinance.account;

import com.wudaifinance.support.ApiTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 菜单、操作、角色与用户之间的关联。 */
class MenuAndRoleApiTest extends ApiTest {

    /** 菜单与角色是迁移写入的数据，不随其他表清空，这里只删自己新增的。 */
    @AfterEach
    void removeCreated() {
        jdbc.update("delete from app_role where not builtin");
        jdbc.update("delete from app_action where not builtin");
        jdbc.update("delete from app_menu where not builtin and parent_id is not null");
        jdbc.update("delete from app_menu where not builtin");
        jdbc.update("update app_menu set visible = true, sort_order = 20 where path = '/news'");
    }

    private long menuId(String name) {
        return jdbc.queryForObject("select id from app_menu where name = ?", Long.class, name);
    }

    private long actionId(String code) {
        return jdbc.queryForObject("select id from app_action where code = ?", Long.class, code);
    }

    private static String menu(String name, Long parentId, String path) {
        return menu(name, parentId, path, path.startsWith("/admin/") ? "ADMIN" : "SITE");
    }

    private static String menu(String name, Long parentId, String path, String area) {
        return """
                {"name":"%s","parentId":%s,"path":"%s","area":"%s","icon":"","sortOrder":90,"visible":true}""".formatted(name, parentId, path, area);
    }

    private static String role(String code, String... actions) {
        return """
                {"code":"%s","name":"测试角色","description":"","actions":[%s]}""".formatted(code,
                String.join(",", java.util.Arrays.stream(actions).map(a -> '"' + a + '"').toList()));
    }

    @Test
    void navigationFollowsRoles() throws Exception {
        String admin = admin(), user = user("plain");
        as(user, get("/api/auth/me")).andExpect(jsonPath("$.menus[*].name", contains("市场", "资讯", "提问", "提醒", "消息")))
                .andExpect(jsonPath("$.adminMenus", empty()));
        as(admin, get("/api/auth/me")).andExpect(jsonPath("$.adminMenus[*].name", contains("工作台", "运营后台", "系统管理")))
                .andExpect(jsonPath("$.adminMenus[?(@.name == '系统管理')].children[*].name", contains("用户管理", "角色管理", "菜单管理")));
    }

    @Test
    void createdMenuActionAndRoleReachTheUser() throws Exception {
        String admin = admin(), user = user("analyst");
        as(admin, json(post("/api/admin/menus"), menu("报表", null, ""))).andExpect(status().isCreated());
        as(admin, json(post("/api/admin/menus"), menu("月报", menuId("报表"), "https://example.com/monthly"))).andExpect(status().isCreated());
        as(admin, json(post("/api/admin/menus/{id}/actions", menuId("月报")), "{\"code\":\"report:view\",\"name\":\"查看\"}")).andExpect(status().isCreated());
        // 新操作自动属于管理员，其他人看不到
        as(admin, get("/api/auth/me")).andExpect(jsonPath("$.permissions", hasItem("report:view")));
        as(user, get("/api/auth/me")).andExpect(jsonPath("$.menus[*].name", not(hasItem("报表"))));

        as(admin, json(post("/api/admin/roles"), role("ANALYST", "report:view"))).andExpect(status().isCreated());
        as(admin, json(put("/api/admin/users/{id}/roles", idOf("analyst")), "{\"roleCodes\":[\"USER\",\"ANALYST\"]}")).andExpect(status().isOk());
        as(user, get("/api/auth/me")).andExpect(jsonPath("$.permissions", hasItem("report:view")))
                .andExpect(jsonPath("$.menus[?(@.name == '报表')].children[*].name", contains("月报")));

        as(admin, delete("/api/admin/menus/{id}", menuId("月报"))).andExpect(status().isConflict());
        as(admin, delete("/api/admin/actions/{id}", actionId("report:view"))).andExpect(status().isNoContent());
        as(user, get("/api/auth/me")).andExpect(jsonPath("$.permissions", not(hasItem("report:view"))));
        as(admin, delete("/api/admin/menus/{id}", menuId("月报"))).andExpect(status().isNoContent());
        as(admin, delete("/api/admin/menus/{id}", menuId("报表"))).andExpect(status().isNoContent());
    }

    @Test
    void removingAnActionFromARoleTakesEffectImmediately() throws Exception {
        String admin = admin(), helper = user("helper");
        as(admin, json(post("/api/admin/roles"), role("HELPER", "user:read", "user:status"))).andExpect(status().isCreated());
        as(admin, json(put("/api/admin/users/{id}/roles", idOf("helper")), "{\"roleCodes\":[\"HELPER\"]}")).andExpect(status().isOk());
        as(helper, get("/api/admin/users")).andExpect(status().isOk());
        as(helper, json(put("/api/admin/users/{id}/plan", idOf("helper")), "{\"plan\":\"PRO\",\"extraTaskQuota\":0}")).andExpect(status().isForbidden());
        // 不能停用权限比自己多的人
        as(helper, json(put("/api/admin/users/{id}/enabled", idOf("admin")), "{\"enabled\":false}")).andExpect(status().isForbidden());
        as(admin, json(put("/api/admin/roles/HELPER"), role("HELPER", "user:status"))).andExpect(status().isOk());
        as(helper, get("/api/admin/users")).andExpect(status().isForbidden());
    }

    @Test
    void cannotGrantActionsOneDoesNotHold() throws Exception {
        String admin = admin(), lead = user("lead");
        as(admin, json(post("/api/admin/roles"), role("LEAD", "user:read", "user:role", "role:read", "role:manage"))).andExpect(status().isCreated());
        as(admin, json(put("/api/admin/users/{id}/roles", idOf("lead")), "{\"roleCodes\":[\"LEAD\"]}")).andExpect(status().isOk());
        as(lead, json(put("/api/admin/users/{id}/roles", idOf("lead")), "{\"roleCodes\":[\"LEAD\",\"ADMIN\"]}")).andExpect(status().isForbidden());
        as(lead, json(put("/api/admin/roles/LEAD"), role("LEAD", "user:read", "user:role", "role:read", "role:manage", "menu:manage"))).andExpect(status().isForbidden());
        as(lead, json(post("/api/admin/roles"), role("SMALL", "user:read"))).andExpect(status().isCreated());
    }

    @Test
    void builtinItemsAreProtectedAndInputIsValidated() throws Exception {
        String admin = admin();
        as(admin, delete("/api/admin/menus/{id}", menuId("资讯"))).andExpect(status().isConflict());
        as(admin, delete("/api/admin/actions/{id}", actionId("news:read"))).andExpect(status().isConflict());
        as(admin, json(put("/api/admin/menus/{id}", menuId("资讯")), menu("资讯", null, "/other"))).andExpect(status().isConflict());
        as(admin, json(put("/api/admin/menus/{id}", menuId("菜单管理")), menu("菜单管理", menuId("系统管理"), "/admin/menus").replace("true", "false"))).andExpect(status().isConflict());
        as(admin, json(put("/api/admin/roles/ADMIN"), role("ADMIN", "user:read"))).andExpect(status().isConflict());
        as(admin, json(post("/api/admin/menus"), menu("坏地址", null, "javascript:alert(1)"))).andExpect(status().isBadRequest());
        as(admin, json(post("/api/admin/menus"), menu("错放", null, "/x", "ADMIN"))).andExpect(status().isBadRequest());
        as(admin, json(post("/api/admin/menus"), menu("错放", menuId("系统管理"), "/x", "SITE"))).andExpect(status().isBadRequest());
        as(admin, json(post("/api/admin/menus"), menu("重复", null, "/news"))).andExpect(status().isConflict());
        as(admin, json(post("/api/admin/menus"), menu("三级", menuId("用户管理"), "/admin/x"))).andExpect(status().isBadRequest());
        as(admin, json(post("/api/admin/menus/{id}/actions", menuId("运营后台")), "{\"code\":\"a:b\",\"name\":\"x\"}")).andExpect(status().isBadRequest());
        as(admin, json(post("/api/admin/menus/{id}/actions", menuId("资讯")), "{\"code\":\"BAD\",\"name\":\"x\"}")).andExpect(status().isBadRequest());
        as(admin, json(post("/api/admin/roles"), role("X_1", "no:such"))).andExpect(status().is4xxClientError());
        as(admin, json(put("/api/admin/menus/{id}", menuId("资讯")), menu("资讯", null, "/news").replace("true", "false"))).andExpect(status().isNoContent());
        as(admin, get("/api/auth/me")).andExpect(jsonPath("$.menus[*].name", not(hasItem("资讯"))));
    }
}
