package com.wudaifinance.market.config;

import com.wudaifinance.market.service.MarketService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 演示证券，名称和行情全部虚构。只在 demo 配置下写入空库。 */
@Component
@ConditionalOnProperty(name = "wudai.demo-data", havingValue = "true")
public class DemoInstruments implements ApplicationRunner {
    private final MarketService market;

    public DemoInstruments(MarketService market) {
        this.market = market;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!market.isEmpty()) return;
        String[][] stocks = {{"DEMO1", "示例科技"}, {"DEMO2", "示例能源"}, {"DEMO3", "示例银行"},
                {"DEMO4", "示例医药"}, {"DEMO5", "示例消费"}, {"DEMO6", "示例制造"}};
        for (String[] s : stocks) market.add(s[0], "DEMO", s[1], "");
    }
}
