package com.wudaifinance.service;

import com.wudaifinance.entity.Article;
import com.wudaifinance.entity.Instrument;
import com.wudaifinance.exception.UpstreamException;
import com.wudaifinance.model.Bar;
import com.wudaifinance.model.ai.ResearchDraft;
import com.wudaifinance.model.enums.ArticleCategory;
import com.wudaifinance.repository.ArticleRepository;
import com.wudaifinance.repository.InstrumentRepository;
import com.wudaifinance.service.analysis.AnalysisService;
import com.wudaifinance.service.analysis.Patterns;
import com.wudaifinance.util.Texts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;

/** 把行情、技术分析和资讯汇总成一段可以发送给用户的文字。AI 不可用时退回规则模板。 */
@Service
public class ResearchService {
    private static final Logger log = LoggerFactory.getLogger(ResearchService.class);
    public static final String DISCLAIMER = "以上内容仅为信息整理，不构成投资建议。";
    private static final List<ArticleCategory> ALL = List.of(ArticleCategory.values());

    private final AnalysisService analysis;
    private final InstrumentRepository instruments;
    private final ArticleRepository articles;
    private final AiService ai;

    public ResearchService(AnalysisService analysis, InstrumentRepository instruments, ArticleRepository articles,
                           AiService ai) {
        this.analysis = analysis;
        this.instruments = instruments;
        this.articles = articles;
        this.ai = ai;
    }

    public String answer(String question, Long instrumentId) {
        Instrument i = instrumentId == null ? null : instruments.findById(instrumentId).orElse(null);
        String market = i == null ? "" : describe(analysis.analyze(i));
        List<Article> related = i == null ? List.of() : articles.related("," + i.getSymbol() + ",", i.getName(), PageRequest.of(0, 10));
        if (ai.enabled()) {
            Map<Long, Article> pool = new LinkedHashMap<>();
            related.forEach(a -> pool.put(a.getId(), a));
            articles.search(ALL, "", PageRequest.of(0, 30)).forEach(a -> pool.put(a.getId(), a));
            List<Article> list = List.copyOf(pool.values());
            try {
                return render(ai.answer(question, market + "\n" + numbered(list)), list);
            } catch (RuntimeException e) {
                log.warn("AI 回答失败，改用规则模板：{}", Texts.errorOf(e));
            }
        }
        StringBuilder out = new StringBuilder(market);
        List<Article> show = related.isEmpty() ? articles.search(ALL, "", PageRequest.of(0, 5)).getContent() : related.subList(0, Math.min(5, related.size()));
        if (!show.isEmpty()) {
            if (!out.isEmpty()) out.append("\n");
            out.append(related.isEmpty() ? "最新资讯\n" : "相关资讯\n");
            show.forEach(a -> out.append("· ").append(a.getTitle()).append("\n  ").append(a.getUrl()).append("\n"));
        }
        if (out.isEmpty()) out.append("暂时没有相关数据。\n");
        return out.append("\n").append(DISCLAIMER).toString();
    }

    /** 群发简报草稿。 */
    public String digest() {
        List<Article> list = articles.search(ALL, "", PageRequest.of(0, 40)).getContent();
        if (list.isEmpty()) return "";
        if (ai.enabled()) {
            try {
                return render(ai.digest(numbered(list)), list);
            } catch (RuntimeException e) {
                throw new UpstreamException("AI 生成简报失败：" + Texts.errorOf(e));
            }
        }
        StringBuilder out = new StringBuilder("近期资讯\n\n");
        list.stream().limit(10).forEach(a -> out.append("· ").append(a.getTitle()).append("\n  ").append(a.getUrl()).append("\n"));
        return out.append("\n").append(DISCLAIMER).toString();
    }

    private static String numbered(List<Article> list) {
        StringBuilder out = new StringBuilder("资讯：\n");
        for (int n = 0; n < list.size(); n++) {
            Article a = list.get(n);
            out.append("[").append(n + 1).append("] ").append(a.getPublishedAt()).append(" ").append(a.getSourceName()).append("：")
                    .append(a.getTitle()).append("\n").append(Texts.truncate(a.getAiSummary() != null ? a.getAiSummary() : a.getExcerpt(), 500)).append("\n");
        }
        return out.toString();
    }

    /** 链接由程序按编号附上，不采用模型输出的链接。 */
    static String render(ResearchDraft d, List<Article> list) {
        StringBuilder out = new StringBuilder(d.body().trim()).append("\n");
        List<Integer> used = d.sources().stream().filter(n -> n >= 1 && n <= list.size()).distinct().toList();
        if (!used.isEmpty()) {
            out.append("\n参考资料\n");
            used.forEach(n -> out.append("[").append(n).append("] ").append(list.get(n - 1).getTitle()).append("\n  ").append(list.get(n - 1).getUrl()).append("\n"));
        }
        return out.append("\n").append(DISCLAIMER).toString();
    }

    static String describe(AnalysisService.Report r) {
        if (r.bars().size() < 2) return r.name() + "（" + r.symbol() + "）暂无行情数据。\n";
        Bar last = r.bars().getLast(), prev = r.bars().get(r.bars().size() - 2);
        StringBuilder out = new StringBuilder("%s（%s）%s%s 收盘 %.2f %s，较前一日 %+.2f%%\n".formatted(r.name(), r.symbol(),
                r.demo() ? "[模拟数据] " : "", last.date(), last.close(), r.currency(), (last.close() / prev.close() - 1) * 100));
        r.signals().forEach(s -> out.append("· ").append(s.label()).append("：").append(s.value()).append("（").append(s.note()).append("）\n"));
        List<Patterns.Match> recent = r.patterns().stream().filter(p -> p.date().isAfter(last.date().minusDays(30))).toList();
        if (!recent.isEmpty()) {
            out.append("近 30 天出现的形态\n");
            recent.reversed().stream().limit(5).forEach(p -> out.append("· ").append(p.date()).append(" ").append(p.name()).append("：").append(p.detail()).append("\n"));
        }
        return out.toString();
    }
}
