package com.wudaifinance.service.analysis;

import com.wudaifinance.entity.Instrument;
import com.wudaifinance.model.Bar;
import com.wudaifinance.repository.BarStore;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class AnalysisService {
    private final BarStore store;

    public AnalysisService(BarStore store) {
        this.store = store;
    }

    /** tone 只描述指标状态：UP 偏强 / DOWN 偏弱 / FLAT 中性，不构成买卖建议。 */
    public record Signal(String label, String value, String tone, String note) {}

    public record Lines(Double[] ma5, Double[] ma10, Double[] ma20, Double[] ma60, Indicators.Bollinger boll,
                        Indicators.Macd macd, Double[] rsi14, Indicators.Kdj kdj) {}

    public record Report(Long id, String symbol, String name, String exchange, String currency, boolean demo,
                         LocalDate asOf, List<Bar> bars, Lines lines, List<Signal> signals, List<Patterns.Match> patterns) {}

    public Report analyze(Instrument i) {
        List<Bar> bars = store.load(i.getId());
        double[] close = Indicators.series(bars, Bar::close);
        Lines lines = new Lines(Indicators.sma(close, 5), Indicators.sma(close, 10), Indicators.sma(close, 20),
                Indicators.sma(close, 60), Indicators.bollinger(close, 20, 2), Indicators.macd(close),
                Indicators.rsi(close, 14), Indicators.kdj(bars));
        return new Report(i.getId(), i.getSymbol(), i.getName(), i.getExchange(), i.getCurrency(), i.getProvider().equals("demo"),
                bars.isEmpty() ? null : bars.getLast().date(), bars, lines, signals(bars, lines), Patterns.detect(bars));
    }

    private static List<Signal> signals(List<Bar> bars, Lines l) {
        List<Signal> out = new ArrayList<>();
        int i = bars.size() - 1;
        if (i < 60) return out;
        double c = bars.get(i).close(), ma20 = l.ma20()[i], ma60 = l.ma60()[i];
        if (c > ma20 && ma20 > ma60) out.add(new Signal("趋势", "多头排列", "UP", "收盘价 > MA20 > MA60"));
        else if (c < ma20 && ma20 < ma60) out.add(new Signal("趋势", "空头排列", "DOWN", "收盘价 < MA20 < MA60"));
        else out.add(new Signal("趋势", "方向不明", "FLAT", "收盘价与 MA20、MA60 交错"));

        double dif = l.macd().dif()[i], dea = l.macd().dea()[i];
        out.add(new Signal("MACD", dif > dea ? "DIF 在 DEA 上方" : "DIF 在 DEA 下方", dif > dea ? "UP" : "DOWN",
                "DIF %.2f，DEA %.2f".formatted(dif, dea)));

        double rsi = l.rsi14()[i];
        out.add(new Signal("RSI(14)", "%.1f".formatted(rsi), rsi >= 70 || rsi <= 30 ? "FLAT" : rsi > 50 ? "UP" : "DOWN",
                rsi >= 70 ? "进入超买区（70 以上）" : rsi <= 30 ? "进入超卖区（30 以下）" : "处于 30 到 70 的常规区间"));

        double k = l.kdj().k()[i], d = l.kdj().d()[i];
        out.add(new Signal("KDJ", "K %.1f / D %.1f".formatted(k, d), k > d ? "UP" : "DOWN", k > d ? "K 在 D 上方" : "K 在 D 下方"));

        double up = l.boll().upper()[i], low = l.boll().lower()[i];
        out.add(new Signal("布林带", c > up ? "突破上轨" : c < low ? "跌破下轨" : "带内 %.0f%%".formatted(up == low ? 50 : (c - low) / (up - low) * 100),
                "FLAT", "上轨 %.2f，下轨 %.2f".formatted(up, low)));

        double hi = 0, lo = Double.MAX_VALUE;
        for (Bar b : bars.subList(i - 19, i + 1)) {
            hi = Math.max(hi, b.high());
            lo = Math.min(lo, b.low());
        }
        out.add(new Signal("20 日区间", "%.2f – %.2f".formatted(lo, hi), "FLAT", "近 20 日最低价与最高价，可作支撑、压力参考"));
        double atr = Indicators.atr(bars, 14)[i];
        out.add(new Signal("波动率 ATR", "%.1f%%".formatted(atr / c * 100), "FLAT", "近 14 日平均真实波幅 %.2f".formatted(atr)));
        return out;
    }
}
