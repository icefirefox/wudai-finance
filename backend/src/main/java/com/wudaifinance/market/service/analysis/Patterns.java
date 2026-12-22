package com.wudaifinance.market.service.analysis;

import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.api.StockReport;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.wudaifinance.market.api.StockReport.Bias.*;

/**
 * K 线与价格形态识别。每个形态只用确认日及之前的数据判定，因此历史标注不会因后续走势而改变。
 * 阈值是常见经验值，不代表预测能力。
 */
public final class Patterns {
    /** 拐点左右各需 5 根 K 线确认。 */
    private static final int PIVOT = 5;

    private Patterns() {}

    public static List<StockReport.Match> detect(List<Bar> bars) {
        List<StockReport.Match> out = new ArrayList<>();
        candles(bars, out);
        crosses(bars, out);
        breakouts(bars, out);
        doubles(bars, out, true);
        doubles(bars, out, false);
        headShoulders(bars, out, true);
        headShoulders(bars, out, false);
        out.sort(Comparator.comparing(StockReport.Match::date));
        return out;
    }

    private static double body(Bar b) {
        return Math.abs(b.close() - b.open());
    }

    private static boolean up(Bar b) {
        return b.close() > b.open();
    }

    private static boolean down(Bar b) {
        return b.close() < b.open();
    }

    private static void candles(List<Bar> bars, List<StockReport.Match> out) {
        for (int i = 15; i < bars.size(); i++) {
            Bar c = bars.get(i), p = bars.get(i - 1), pp = bars.get(i - 2);
            double avg = 0;
            for (int x = i - 12; x < i - 2; x++) avg += body(bars.get(x)) / 10;
            double range = c.high() - c.low(), body = body(c);
            if (range <= 0 || avg <= 0) continue;
            double upper = c.high() - Math.max(c.open(), c.close()), lower = Math.min(c.open(), c.close()) - c.low();
            // 形态出现之前 7 根的涨跌，作为所处趋势
            double before = bars.get(i - 3).close() / bars.get(i - 10).close() - 1;
            boolean falling = before < -0.03, rising = before > 0.03;

            if (falling && lower >= 2 * body && upper <= range * 0.1 && body >= range * 0.1)
                out.add(one("HAMMER", "锤子线", BULLISH, c, "下跌后出现长下影线，盘中下探后收回"));
            if (rising && upper >= 2 * body && lower <= range * 0.1 && body >= range * 0.1)
                out.add(one("SHOOTING_STAR", "射击之星", BEARISH, c, "上涨后出现长上影线，冲高回落"));
            if (falling && down(p) && up(c) && body > avg && c.open() <= p.close() && c.close() >= p.open())
                out.add(new StockReport.Match("BULL_ENGULF", "看涨吞没", BULLISH, p.date(), c.date(), "阳线实体完全覆盖前一日阴线实体"));
            if (rising && up(p) && down(c) && body > avg && c.open() >= p.close() && c.close() <= p.open())
                out.add(new StockReport.Match("BEAR_ENGULF", "看跌吞没", BEARISH, p.date(), c.date(), "阴线实体完全覆盖前一日阳线实体"));
            boolean star = body(pp) > avg && body(p) < body(pp) * 0.35 && body > avg * 0.8;
            double mid = (pp.open() + pp.close()) / 2;
            if (falling && star && down(pp) && up(c) && c.close() > mid && Math.max(p.open(), p.close()) <= pp.close() * 1.005)
                out.add(new StockReport.Match("MORNING_STAR", "早晨之星", BULLISH, pp.date(), c.date(), "长阴、小实体、长阳依次出现，收复首日一半以上跌幅"));
            if (rising && star && up(pp) && down(c) && c.close() < mid && Math.min(p.open(), p.close()) >= pp.close() * 0.995)
                out.add(new StockReport.Match("EVENING_STAR", "黄昏之星", BEARISH, pp.date(), c.date(), "长阳、小实体、长阴依次出现，回吐首日一半以上涨幅"));
            boolean solid = body(pp) > avg && body(p) > avg && body > avg;
            if (solid && up(pp) && up(p) && up(c) && p.close() > pp.close() && c.close() > p.close()
                    && p.open() > pp.open() && p.open() < pp.close() && c.open() > p.open() && c.open() < p.close())
                out.add(new StockReport.Match("THREE_SOLDIERS", "红三兵", BULLISH, pp.date(), c.date(), "连续三根实体较大的阳线，收盘价逐日抬高"));
            if (solid && down(pp) && down(p) && down(c) && p.close() < pp.close() && c.close() < p.close()
                    && p.open() < pp.open() && p.open() > pp.close() && c.open() < p.open() && c.open() > p.close())
                out.add(new StockReport.Match("THREE_CROWS", "三只乌鸦", BEARISH, pp.date(), c.date(), "连续三根实体较大的阴线，收盘价逐日走低"));
        }
    }

    private static StockReport.Match one(String code, String name, StockReport.Bias bias, Bar b, String detail) {
        return new StockReport.Match(code, name, bias, b.date(), b.date(), detail);
    }

    private static void crosses(List<Bar> bars, List<StockReport.Match> out) {
        double[] close = Indicators.series(bars, Bar::close);
        int[][] pairs = {{5, 20}, {20, 60}};
        for (int[] pair : pairs) {
            Double[] fast = Indicators.sma(close, pair[0]), slow = Indicators.sma(close, pair[1]);
            for (int i = pair[1]; i < close.length; i++) {
                double prev = fast[i - 1] - slow[i - 1], now = fast[i] - slow[i];
                String label = "MA" + pair[0] + "/MA" + pair[1];
                if (prev <= 0 && now > 0)
                    out.add(one("GOLDEN_CROSS", label + " 金叉", BULLISH, bars.get(i), "短期均线上穿长期均线"));
                if (prev >= 0 && now < 0)
                    out.add(one("DEATH_CROSS", label + " 死叉", BEARISH, bars.get(i), "短期均线下穿长期均线"));
            }
        }
    }

    private static void breakouts(List<Bar> bars, List<StockReport.Match> out) {
        for (int i = 60; i < bars.size(); i++) {
            double hi = 0, lo = Double.MAX_VALUE, vol = 0;
            for (int x = i - 60; x < i; x++) {
                hi = Math.max(hi, bars.get(x).high());
                lo = Math.min(lo, bars.get(x).low());
                if (x >= i - 20) vol += bars.get(x).volume() / 20.0;
            }
            Bar b = bars.get(i);
            if (b.volume() < vol * 1.5) continue;
            if (b.close() > hi) out.add(one("BREAKOUT", "放量突破", BULLISH, b, "收盘突破前 60 日高点 %.2f，成交量超过 20 日均量 1.5 倍".formatted(hi)));
            if (b.close() < lo) out.add(one("BREAKDOWN", "放量破位", BEARISH, b, "收盘跌破前 60 日低点 %.2f，成交量超过 20 日均量 1.5 倍".formatted(lo)));
        }
    }

    /** 上下镜像：取负后，底部形态与顶部形态共用同一套判断。 */
    private static double extreme(Bar b, boolean bottom) {
        return bottom ? -b.low() : b.high();
    }

    private static List<Integer> pivots(List<Bar> bars, boolean bottom) {
        List<Integer> out = new ArrayList<>();
        for (int i = PIVOT; i < bars.size() - PIVOT; i++) {
            boolean ok = true;
            for (int x = i - PIVOT; ok && x <= i + PIVOT; x++) {
                double a = extreme(bars.get(x), bottom), b = extreme(bars.get(i), bottom);
                ok = x == i || (x < i ? a < b : a <= b);
            }
            if (ok) out.add(i);
        }
        return out;
    }

    /** 颈线：底部形态取两拐点间最高价，顶部形态取最低价。 */
    private static double neck(List<Bar> bars, int from, int to, boolean bottom) {
        double n = bottom ? 0 : Double.MAX_VALUE;
        for (int x = from; x <= to; x++) n = bottom ? Math.max(n, bars.get(x).high()) : Math.min(n, bars.get(x).low());
        return n;
    }

    /** 最后拐点确认后 40 根内首次收盘越过颈线的位置；若此前形态已被破坏或早已越线则返回 -1。 */
    private static int confirm(List<Bar> bars, int last, double neck, double invalid, boolean bottom) {
        for (int i = last + 1; i < Math.min(bars.size(), last + 41); i++) {
            double c = bars.get(i).close();
            if (bottom ? c < invalid : c > invalid) return -1;
            if (bottom ? c > neck : c < neck) return i >= last + PIVOT ? i : -1;
        }
        return -1;
    }

    private static double price(Bar b, boolean bottom) {
        return bottom ? b.low() : b.high();
    }

    private static void doubles(List<Bar> bars, List<StockReport.Match> out, boolean bottom) {
        List<Integer> p = pivots(bars, bottom);
        for (int n = 1; n < p.size(); n++) {
            int a = p.get(n - 1), b = p.get(n);
            double pa = price(bars.get(a), bottom), pb = price(bars.get(b), bottom);
            if (b - a < 10 || b - a > 60 || Math.abs(pa / pb - 1) > 0.03) continue;
            double neck = neck(bars, a, b, bottom);
            if (Math.abs(neck / ((pa + pb) / 2) - 1) < 0.05) continue;
            int at = confirm(bars, b, neck, bottom ? Math.min(pa, pb) : Math.max(pa, pb), bottom);
            if (at < 0) continue;
            out.add(new StockReport.Match(bottom ? "DOUBLE_BOTTOM" : "DOUBLE_TOP", bottom ? "双底（W 底）" : "双顶（M 头）",
                    bottom ? BULLISH : BEARISH, bars.get(a).date(), bars.get(at).date(),
                    "两个%s点 %.2f、%.2f 接近，收盘%s颈线 %.2f".formatted(bottom ? "低" : "高", pa, pb, bottom ? "突破" : "跌破", neck)));
        }
    }

    private static void headShoulders(List<Bar> bars, List<StockReport.Match> out, boolean bottom) {
        List<Integer> p = pivots(bars, bottom);
        for (int n = 2; n < p.size(); n++) {
            int l = p.get(n - 2), h = p.get(n - 1), r = p.get(n);
            double pl = price(bars.get(l), bottom), ph = price(bars.get(h), bottom), pr = price(bars.get(r), bottom);
            boolean head = bottom ? ph < pl * 0.97 && ph < pr * 0.97 : ph > pl * 1.03 && ph > pr * 1.03;
            if (!head || r - l > 120 || Math.abs(pl / pr - 1) > 0.05) continue;
            double n1 = neck(bars, l, h, bottom), n2 = neck(bars, h, r, bottom);
            double neck = bottom ? Math.max(n1, n2) : Math.min(n1, n2);
            int at = confirm(bars, r, neck, ph, bottom);
            if (at < 0) continue;
            out.add(new StockReport.Match(bottom ? "INV_HEAD_SHOULDERS" : "HEAD_SHOULDERS", bottom ? "头肩底" : "头肩顶",
                    bottom ? BULLISH : BEARISH, bars.get(l).date(), bars.get(at).date(),
                    "头部 %.2f，两肩 %.2f、%.2f，收盘%s颈线 %.2f".formatted(ph, pl, pr, bottom ? "突破" : "跌破", neck)));
        }
    }
}
