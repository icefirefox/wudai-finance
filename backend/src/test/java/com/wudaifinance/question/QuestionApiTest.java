package com.wudaifinance.question;

import com.wudaifinance.support.ApiTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 提问与人工回复。 */
class QuestionApiTest extends ApiTest {

    @Test
    void questionIsAnsweredByEditorNotAutomatically() throws Exception {
        String admin = admin(), token = user("asker");
        for (int i = 0; i < 3; i++) as(token, json(post("/api/questions"), "{\"content\":\"示例问题\"}")).andExpect(status().isCreated());
        as(token, json(post("/api/questions"), "{\"content\":\"示例问题\"}")).andExpect(status().isTooManyRequests());
        String queue = as(admin, get("/api/admin/questions")).andExpect(jsonPath("$.totalElements").value(3)).andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(queue, "$.items[0].id");
        as(admin, post("/api/admin/questions/{id}/draft", id)).andExpect(jsonPath("$.draft", containsString("模型草稿")));
        as(token, get("/api/questions")).andExpect(jsonPath("$.items[2].status").value("OPEN")).andExpect(jsonPath("$.items[2].answer").value(nullValue()));
        String answer = "{\"answer\":\"人工整理的回复\",\"email\":false}";
        as(admin, json(post("/api/admin/questions/{id}/answer", id), answer)).andExpect(status().isNoContent());
        as(admin, json(post("/api/admin/questions/{id}/answer", id), answer)).andExpect(status().isConflict());
        as(token, get("/api/questions")).andExpect(jsonPath("$.items[2].answer").value("人工整理的回复"));
        as(token, get("/api/messages")).andExpect(jsonPath("$.items[0].kind").value("ANSWER"));
    }
}
