package com.wudaifinance;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** 其他测试关闭了后台任务；这里确认按默认配置（开启后台任务）也能启动。 */
@SpringBootTest(properties = "wudai.jobs-enabled=true")
class ApplicationWithJobsTest {

    @Test
    void startsWithBackgroundJobsEnabled() {
    }
}
