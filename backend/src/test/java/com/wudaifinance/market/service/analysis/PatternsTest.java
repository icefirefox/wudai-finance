package com.wudaifinance.market.service.analysis;

import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.api.StockReport;
import com.wudaifinance.market.client.DemoMarketDataProvider;
import com.wudaifinance.market.entity.Instrument;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PatternsTest {

    private final List<Bar> bars = new ArrayList<>();

    private void bar(double open, double high, double low, double close) {
        bars.add(new Bar(LocalDate.of(2025, 1, 1).plusDays(bars.size()), open, high, low, close, 1000));
    }

    /** 从当前价线性走到 target，用 n 根 K 线。 */
    private void walk(double target, int n) {
        double from = bars.isEmpty() ? target : bars.getLast().close(), step = (target - from) / n;
        for (int i = 1; i <= n; i++) {
            double c = from + step * i, o = c - step;
            bar(o, Math.max(o, c) + 0.1, Math.min(o, c) - 0.1, c);
        }
    }

    private List<String> codes() {
        return Patterns.detect(bars).stream().map(StockReport.Match::code).toList();
    }

    @Test
    void doubleBottomConfirmedOnNecklineBreak() {
        walk(120, 10);
        walk(100, 15);
        walk(110, 10);
        walk(100.5, 10);
        walk(109, 9);
        assertThat(codes()).doesNotContain("DOUBLE_BOTTOM");
        walk(113, 3);
        assertThat(codes()).containsOnlyOnce("DOUBLE_BOTTOM").doesNotContain("DOUBLE_TOP");
    }

    @Test
    void doubleTop() {
        walk(80, 10);
        walk(100, 15);
        walk(90, 10);
        walk(99.5, 10);
        walk(87, 12);
        assertThat(codes()).containsOnlyOnce("DOUBLE_TOP").doesNotContain("DOUBLE_BOTTOM");
    }

    @Test
    void headAndShouldersTopAndBottom() {
        walk(80, 10);
        walk(100, 12);
        walk(92, 8);
        walk(110, 12);
        walk(92, 12);
        walk(101, 8);
        walk(88, 12);
        assertThat(codes()).containsOnlyOnce("HEAD_SHOULDERS");

        List<Bar> mirrored = bars.stream().map(b -> new Bar(b.date(), 200 - b.open(), 200 - b.low(), 200 - b.high(), 200 - b.close(), b.volume())).toList();
        assertThat(Patterns.detect(mirrored)).extracting(StockReport.Match::code).containsOnlyOnce("INV_HEAD_SHOULDERS");
    }

    @Test
    void candlesNeedPriorTrend() {
        walk(100, 1);
        walk(85, 20);
        bar(85.2, 85.3, 82, 84.7);
        assertThat(codes()).contains("HAMMER");
        bars.clear();
        walk(100, 1);
        for (int i = 0; i < 20; i++) bar(100, 100.6, 99.4, i % 2 == 0 ? 100.5 : 99.5);
        bar(100, 100.1, 96, 99.5);
        assertThat(codes()).doesNotContain("HAMMER");
    }

    @Test
    void bullishEngulfing() {
        walk(100, 1);
        walk(85, 20);
        bar(84.9, 87, 84, 86.8);
        assertThat(codes()).contains("BULL_ENGULF");
    }

    /** 截断后重新识别，结果必须是完整结果的前缀：保证没有使用未来数据。 */
    @Test
    void neverLooksAhead() {
        for (String symbol : List.of("DEMO1", "DEMO2", "DEMO3", "DEMO4")) {
            Instrument i = new Instrument();
            i.setSymbol(symbol);
            List<Bar> all = new DemoMarketDataProvider().fetchDaily(i);
            List<StockReport.Match> full = Patterns.detect(all);
            assertThat(full).isNotEmpty();
            for (int n = 100; n < all.size(); n += 7) {
                LocalDate end = all.get(n - 1).date();
                assertThat(Patterns.detect(all.subList(0, n))).containsExactlyInAnyOrderElementsOf(
                        full.stream().filter(m -> !m.date().isAfter(end)).toList());
            }
        }
    }

    @Test
    void shortSeriesIsHandled() {
        assertThat(Patterns.detect(List.of())).isEmpty();
        walk(10, 3);
        assertThat(codes()).isEmpty();
    }
}
