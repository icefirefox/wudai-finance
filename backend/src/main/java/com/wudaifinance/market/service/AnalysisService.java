package com.wudaifinance.market.service;

import com.wudaifinance.common.exception.NotFoundException;
import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.api.StockAnalysis;
import com.wudaifinance.market.api.StockReport;
import com.wudaifinance.market.entity.Instrument;
import com.wudaifinance.market.repository.BarStore;
import com.wudaifinance.market.repository.InstrumentRepository;
import com.wudaifinance.market.service.analysis.Indicators;
import com.wudaifinance.market.service.analysis.Patterns;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AnalysisService implements StockAnalysis {
    private final InstrumentRepository instruments;
    private final BarStore store;

    public AnalysisService(InstrumentRepository instruments, BarStore store) {
        this.instruments = instruments;
        this.store = store;
    }

    @Override
    public StockReport analyze(Long instrumentId) {
        Instrument i = instruments.findById(instrumentId).orElseThrow(() -> new NotFoundException("证券不存在"));
        List<Bar> bars = store.load(i.getId());
        double[] close = Indicators.series(bars, Bar::close);
        StockReport.Lines lines = new StockReport.Lines(Indicators.sma(close, 5), Indicators.sma(close, 10), Indicators.sma(close, 20),
                Indicators.sma(close, 60), Indicators.bollinger(close, 20, 2), Indicators.macd(close),
                Indicators.rsi(close, 14), Indicators.kdj(bars));
        return new StockReport(i.getId(), i.getSymbol(), i.getName(), i.getExchange(), i.getCurrency(), i.getProvider().equals("demo"),
                bars.isEmpty() ? null : bars.getLast().date(), bars, lines, signals(bars, lines), Patterns.detect(bars));
    }

    private static List<StockReport.Signal> signals(List<Bar> bars, StockReport.Lines l) {
        List<StockReport.Signal> out = new ArrayList<>();
        int i = bars.size() - 1;
        if (i < 60) return out;
        double c = bars.get(i).close(), ma20 = l.ma20()[i], ma60 = l.ma60()[i];
        if (c > ma20 && ma20 > ma60) out.add(new StockReport.Signal("趋势", "多头排列", "UP", "收盘价 > MA20 > MA60"));
        else if (c < ma20 && ma20 < ma60) out.add(new StockReport.Signal("趋势", "空头排列", "DOWN", "收盘价 < MA20 < MA60"));
        else out.add(new StockReport.Signal("趋势", "方向不明", "FLAT", "收盘价与 MA20、MA60 交错"));

        double dif = l.macd().dif()[i], dea = l.macd().dea()[i];
        out.add(new StockReport.Signal("MACD", dif > dea ? "DIF 在 DEA 上方" : "DIF 在 DEA 下方", dif > dea ? "UP" : "DOWN",
                "DIF %.2f，DEA %.2f".formatted(dif, dea)));

        double rsi = l.rsi14()[i];
        out.add(new StockReport.Signal("RSI(14)", "%.1f".formatted(rsi), rsi >= 70 || rsi <= 30 ? "FLAT" : rsi > 50 ? "UP" : "DOWN",
                rsi >= 70 ? "进入超买区（70 以上）" : rsi <= 30 ? "进入超卖区（30 以下）" : "处于 30 到 70 的常规区间"));

        double k = l.kdj().k()[i], d = l.kdj().d()[i];
        out.add(new StockReport.Signal("KDJ", "K %.1f / D %.1f".formatted(k, d), k > d ? "UP" : "DOWN", k > d ? "K 在 D 上方" : "K 在 D 下方"));

        double up = l.boll().upper()[i], low = l.boll().lower()[i];
        out.add(new StockReport.Signal("布林带", c > up ? "突破上轨" : c < low ? "跌破下轨" : "带内 %.0f%%".formatted(up == low ? 50 : (c - low) / (up - low) * 100),
                "FLAT", "上轨 %.2f，下轨 %.2f".formatted(up, low)));

        double hi = 0, lo = Double.MAX_VALUE;
        for (Bar b : bars.subList(i - 19, i + 1)) {
            hi = Math.max(hi, b.high());
            lo = Math.min(lo, b.low());
        }
        out.add(new StockReport.Signal("20 日区间", "%.2f – %.2f".formatted(lo, hi), "FLAT", "近 20 日最低价与最高价，可作支撑、压力参考"));
        double atr = Indicators.atr(bars, 14)[i];
        out.add(new StockReport.Signal("波动率 ATR", "%.1f%%".formatted(atr / c * 100), "FLAT", "近 14 日平均真实波幅 %.2f".formatted(atr)));
        return out;
    }
}
