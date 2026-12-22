package com.wudaifinance.service.analysis;

import com.wudaifinance.model.Bar;


import java.util.List;
import java.util.function.ToDoubleFunction;

/** 技术指标。返回数组与输入等长，样本不足的位置为 null。 */
public final class Indicators {
    private Indicators() {}

    public record Macd(Double[] dif, Double[] dea, Double[] hist) {}

    public record Bollinger(Double[] upper, Double[] middle, Double[] lower) {}

    public record Kdj(Double[] k, Double[] d, Double[] j) {}

    public static double[] series(List<Bar> bars, ToDoubleFunction<Bar> f) {
        return bars.stream().mapToDouble(f).toArray();
    }

    public static Double[] sma(double[] v, int n) {
        Double[] out = new Double[v.length];
        double sum = 0;
        for (int i = 0; i < v.length; i++) {
            sum += v[i];
            if (i >= n) sum -= v[i - n];
            if (i >= n - 1) out[i] = sum / n;
        }
        return out;
    }

    static double[] ema(double[] v, int n) {
        double[] out = new double[v.length];
        double k = 2.0 / (n + 1);
        for (int i = 0; i < v.length; i++) out[i] = i == 0 ? v[0] : v[i] * k + out[i - 1] * (1 - k);
        return out;
    }

    /** MACD(12,26,9)，柱值按国内软件习惯取 2×(DIF−DEA)。前 33 根尚未收敛，不返回。 */
    public static Macd macd(double[] close) {
        int n = close.length;
        double[] fast = ema(close, 12), slow = ema(close, 26), dif = new double[n];
        for (int i = 0; i < n; i++) dif[i] = fast[i] - slow[i];
        double[] dea = ema(dif, 9);
        Double[] a = new Double[n], b = new Double[n], c = new Double[n];
        for (int i = 33; i < n; i++) {
            a[i] = dif[i];
            b[i] = dea[i];
            c[i] = 2 * (dif[i] - dea[i]);
        }
        return new Macd(a, b, c);
    }

    /** RSI，Wilder 平滑。 */
    public static Double[] rsi(double[] close, int n) {
        Double[] out = new Double[close.length];
        double gain = 0, loss = 0;
        for (int i = 1; i < close.length; i++) {
            double change = close[i] - close[i - 1], up = Math.max(change, 0), down = Math.max(-change, 0);
            if (i <= n) {
                gain += up / n;
                loss += down / n;
            } else {
                gain = (gain * (n - 1) + up) / n;
                loss = (loss * (n - 1) + down) / n;
            }
            if (i >= n) out[i] = gain + loss == 0 ? 50 : 100 * gain / (gain + loss);
        }
        return out;
    }

    /** 布林带，总体标准差。 */
    public static Bollinger bollinger(double[] close, int n, double width) {
        Double[] mid = sma(close, n), up = new Double[close.length], low = new Double[close.length];
        for (int i = n - 1; i < close.length; i++) {
            double sq = 0;
            for (int j = i - n + 1; j <= i; j++) sq += Math.pow(close[j] - mid[i], 2);
            double sd = Math.sqrt(sq / n);
            up[i] = mid[i] + width * sd;
            low[i] = mid[i] - width * sd;
        }
        return new Bollinger(up, mid, low);
    }

    /** KDJ(9,3,3)，K、D 初值 50。 */
    public static Kdj kdj(List<Bar> bars) {
        int len = bars.size();
        Double[] k = new Double[len], d = new Double[len], j = new Double[len];
        double pk = 50, pd = 50;
        for (int i = 8; i < len; i++) {
            double hi = Double.NEGATIVE_INFINITY, lo = Double.POSITIVE_INFINITY;
            for (int x = i - 8; x <= i; x++) {
                hi = Math.max(hi, bars.get(x).high());
                lo = Math.min(lo, bars.get(x).low());
            }
            double rsv = hi == lo ? 50 : (bars.get(i).close() - lo) / (hi - lo) * 100;
            pk = pk * 2 / 3 + rsv / 3;
            pd = pd * 2 / 3 + pk / 3;
            k[i] = pk;
            d[i] = pd;
            j[i] = 3 * pk - 2 * pd;
        }
        return new Kdj(k, d, j);
    }

    /** ATR，Wilder 平滑。 */
    public static Double[] atr(List<Bar> bars, int n) {
        Double[] out = new Double[bars.size()];
        double avg = 0;
        for (int i = 1; i < bars.size(); i++) {
            Bar b = bars.get(i);
            double prev = bars.get(i - 1).close();
            double tr = Math.max(b.high() - b.low(), Math.max(Math.abs(b.high() - prev), Math.abs(b.low() - prev)));
            avg = i <= n ? avg + tr / n : (avg * (n - 1) + tr) / n;
            if (i >= n) out[i] = avg;
        }
        return out;
    }
}
