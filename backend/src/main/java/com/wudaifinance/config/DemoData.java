package com.wudaifinance.config;

import com.wudaifinance.entity.Article;
import com.wudaifinance.model.enums.ArticleCategory;
import com.wudaifinance.repository.ArticleRepository;
import com.wudaifinance.repository.InstrumentRepository;
import com.wudaifinance.service.MarketService;
import com.wudaifinance.util.Texts;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/** 演示数据：公司、行情、资讯全部虚构。只在 demo 配置下写入空库。 */
@Component
@ConditionalOnProperty(name = "wudai.demo-data", havingValue = "true")
public class DemoData implements ApplicationRunner {
    private final InstrumentRepository instruments;
    private final MarketService market;
    private final ArticleRepository articles;

    public DemoData(InstrumentRepository instruments, MarketService market, ArticleRepository articles) {
        this.instruments = instruments;
        this.market = market;
        this.articles = articles;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (instruments.count() > 0) return;
        String[][] stocks = {{"DEMO1", "示例科技"}, {"DEMO2", "示例能源"}, {"DEMO3", "示例银行"},
                {"DEMO4", "示例医药"}, {"DEMO5", "示例消费"}, {"DEMO6", "示例制造"}};
        for (String[] s : stocks) market.add(s[0], "DEMO", s[1], "");
        article(1, ArticleCategory.NEWS, "示例科技发布新一代芯片平台", "示例科技称新平台将于下季度量产，首批客户已开始测试。", "POSITIVE", 4, ",DEMO1,");
        article(3, ArticleCategory.NEWS, "示例能源下调全年产量指引", "受设备检修影响，示例能源将全年产量指引下调约一成。", "NEGATIVE", 4, ",DEMO2,");
        article(6, ArticleCategory.NEWS, "虚构央行维持利率不变", "本次会议维持政策利率不变，声明措辞与上次基本一致。", "NEUTRAL", 5, "");
        article(9, ArticleCategory.NEWS, "示例医药三期试验达到主要终点", "公司计划明年上半年提交上市申请，完整数据将在学术会议公布。", "POSITIVE", 3, ",DEMO4,");
        article(26, ArticleCategory.NEWS, "示例消费与示例制造签署供货协议", "协议为期三年，双方未披露金额。", "NEUTRAL", 2, ",DEMO5,DEMO6,");
        article(4, ArticleCategory.LISTING, "示例机器人递交招股书", "拟发行不超过两千万股，募资用于扩建产线。", null, null, "");
        article(30, ArticleCategory.LISTING, "示例云服务确定发行价区间", "预计下周挂牌交易。", null, null, "");
        article(5, ArticleCategory.FILING, "示例银行公布季度业绩", "公告包含经营业绩与财务报表附件。", null, null, ",DEMO3,");
        article(28, ArticleCategory.FILING, "示例制造高管变动", "公司公告首席财务官任期届满离任。", null, null, ",DEMO6,");
    }

    private void article(int hoursAgo, ArticleCategory category, String title, String text, String sentiment, Integer importance, String symbols) {
        Article a = new Article();
        a.setSourceName("演示数据");
        a.setCategory(category);
        a.setTitle(title);
        a.setUrl("https://example.com/demo/" + articles.count());
        a.setUrlHash(Texts.sha256(a.getUrl()));
        a.setExcerpt(text);
        a.setPublishedAt(Instant.now().minus(Duration.ofHours(hoursAgo)));
        a.setAiStatus(Article.AiStatus.SKIPPED);
        a.setAiSentiment(sentiment);
        a.setAiImportance(importance);
        a.setSymbols(symbols);
        articles.save(a);
    }
}
