package com.wudaifinance.research.service;

import com.wudaifinance.ai.api.AiGenerator;
import com.wudaifinance.common.exception.UpstreamException;
import com.wudaifinance.common.util.Texts;
import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.api.StockAnalysis;
import com.wudaifinance.market.api.StockReport;
import com.wudaifinance.news.api.ArticleResponse;
import com.wudaifinance.news.api.News;
import com.wudaifinance.research.api.Research;
import com.wudaifinance.research.model.ResearchDraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.util.*;

/** 把行情、技术分析和资讯汇总成一段可以发送给用户的文字。AI 不可用时退回规则模板。 */
@Service
public class ResearchService implements Research {
    private static final Logger log = LoggerFactory.getLogger(ResearchService.class);
    public static final String DISCLAIMER = "以上内容仅为信息整理，不构成投资建议。";

    private final StockAnalysis analysis;
    private final News news;
    private final AiGenerator ai;
    private final Resource answerPrompt;
    private final Resource digestPrompt;

    public ResearchService(StockAnalysis analysis, News news, AiGenerator ai,
                           @Value("classpath:prompts/answer-question.st") Resource answerPrompt,
                           @Value("classpath:prompts/daily-digest.st") Resource digestPrompt) {
        this.analysis = analysis;
        this.news = news;
        this.ai = ai;
        this.answerPrompt = answerPrompt;
        this.digestPrompt = digestPrompt;
    }

    @Override
    public String answer(String question, Long instrumentId) {
        String market = instrumentId == null ? "" : describe(analysis.analyze(instrumentId));
        List<ArticleResponse> related = instrumentId == null ? List.of() : news.related(instrumentId);
        if (ai.enabled()) {
            Map<Long, ArticleResponse> pool = new LinkedHashMap<>();
            related.forEach(a -> pool.put(a.id(), a));
            news.latest(30).forEach(a -> pool.put(a.id(), a));
            List<ArticleResponse> list = List.copyOf(pool.values());
            try {
                return render(ai.generate(answerPrompt, Map.of("question", question, "material", market + "\n" + numbered(list)), ResearchDraft.class, false), list);
            } catch (RuntimeException e) {
                log.warn("AI 回答失败，改用规则模板：{}", Texts.errorOf(e));
            }
        }
        StringBuilder out = new StringBuilder(market);
        List<ArticleResponse> show = related.isEmpty() ? news.latest(5) : related.subList(0, Math.min(5, related.size()));
        if (!show.isEmpty()) {
            if (!out.isEmpty()) out.append("\n");
            out.append(related.isEmpty() ? "最新资讯\n" : "相关资讯\n");
            show.forEach(a -> out.append("· ").append(a.title()).append("\n  ").append(a.url()).append("\n"));
        }
        if (out.isEmpty()) out.append("暂时没有相关数据。\n");
        return out.append("\n").append(DISCLAIMER).toString();
    }

    @Override
    public String digest() {
        List<ArticleResponse> list = news.latest(40);
        if (list.isEmpty()) return "";
        if (ai.enabled()) {
            try {
                return render(ai.generate(digestPrompt, Map.of("material", numbered(list)), ResearchDraft.class, false), list);
            } catch (RuntimeException e) {
                throw new UpstreamException("AI 生成简报失败：" + Texts.errorOf(e));
            }
        }
        StringBuilder out = new StringBuilder("近期资讯\n\n");
        list.stream().limit(10).forEach(a -> out.append("· ").append(a.title()).append("\n  ").append(a.url()).append("\n"));
        return out.append("\n").append(DISCLAIMER).toString();
    }

    private static String numbered(List<ArticleResponse> list) {
        StringBuilder out = new StringBuilder("资讯：\n");
        for (int n = 0; n < list.size(); n++) {
            ArticleResponse a = list.get(n);
            out.append("[").append(n + 1).append("] ").append(a.publishedAt()).append(" ").append(a.source()).append("：")
                    .append(a.title()).append("\n").append(Texts.truncate(a.summary() != null ? a.summary() : a.excerpt(), 500)).append("\n");
        }
        return out.toString();
    }

    /** 链接由程序按编号附上，不采用模型输出的链接。 */
    static String render(ResearchDraft d, List<ArticleResponse> list) {
        StringBuilder out = new StringBuilder(d.body().trim()).append("\n");
        List<Integer> used = d.sources().stream().filter(n -> n >= 1 && n <= list.size()).distinct().toList();
        if (!used.isEmpty()) {
            out.append("\n参考资料\n");
            used.forEach(n -> out.append("[").append(n).append("] ").append(list.get(n - 1).title()).append("\n  ").append(list.get(n - 1).url()).append("\n"));
        }
        return out.append("\n").append(DISCLAIMER).toString();
    }

    static String describe(StockReport r) {
        if (r.bars().size() < 2) return r.name() + "（" + r.symbol() + "）暂无行情数据。\n";
        Bar last = r.bars().getLast(), prev = r.bars().get(r.bars().size() - 2);
        StringBuilder out = new StringBuilder("%s（%s）%s%s 收盘 %.2f %s，较前一日 %+.2f%%\n".formatted(r.name(), r.symbol(),
                r.demo() ? "[模拟数据] " : "", last.date(), last.close(), r.currency(), (last.close() / prev.close() - 1) * 100));
        r.signals().forEach(s -> out.append("· ").append(s.label()).append("：").append(s.value()).append("（").append(s.note()).append("）\n"));
        List<StockReport.Match> recent = r.patterns().stream().filter(p -> p.date().isAfter(last.date().minusDays(30))).toList();
        if (!recent.isEmpty()) {
            out.append("近 30 天出现的形态\n");
            recent.reversed().stream().limit(5).forEach(p -> out.append("· ").append(p.date()).append(" ").append(p.name()).append("：").append(p.detail()).append("\n"));
        }
        return out.toString();
    }
}
