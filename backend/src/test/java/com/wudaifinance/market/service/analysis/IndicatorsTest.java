package com.wudaifinance.market.service.analysis;

import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.api.StockReport;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class IndicatorsTest {

    @Test
    void movingAverage() {
        assertThat(Indicators.sma(new double[]{1, 2, 3, 4, 5}, 3)).containsExactly(null, null, 2.0, 3.0, 4.0);
        assertThat(Indicators.sma(new double[]{1}, 3)).containsOnlyNulls();
    }

    /** 公开教材（Wilder RSI，14 日）中常用的示例序列，首个值为 70.46。 */
    @Test
    void rsiMatchesPublishedExample() {
        double[] close = {44.3389, 44.0902, 44.1497, 43.6124, 44.3278, 44.8264, 45.0955, 45.4245, 45.8433, 46.0826,
                45.8931, 46.0328, 45.6140, 46.2820, 46.2820, 46.0028, 46.0328};
        Double[] rsi = Indicators.rsi(close, 14);
        assertThat(rsi[13]).isNull();
        assertThat(rsi[14]).isCloseTo(70.5, within(0.1));
        assertThat(rsi[15]).isCloseTo(66.3, within(0.1));
        assertThat(rsi[16]).isCloseTo(66.5, within(0.1));
    }

    @Test
    void rsiExtremes() {
        assertThat(Indicators.rsi(IntStream.range(1, 30).asDoubleStream().toArray(), 14)[20]).isEqualTo(100);
        assertThat(Indicators.rsi(new double[30], 14)[20]).isEqualTo(50);
    }

    @Test
    void bollingerUsesPopulationDeviation() {
        StockReport.Bollinger b = Indicators.bollinger(new double[]{2, 4, 4, 4, 5, 5, 7, 9}, 8, 2);
        assertThat(b.middle()[7]).isEqualTo(5);
        assertThat(b.upper()[7]).isEqualTo(9);
        assertThat(b.lower()[7]).isEqualTo(1);
    }

    @Test
    void macdIsZeroForFlatPriceAndPositiveInUptrend() {
        double[] flat = new double[60];
        assertThat(Indicators.macd(flat).dif()[59]).isZero();
        assertThat(Indicators.macd(flat).dif()[32]).isNull();
        double[] up = IntStream.range(0, 60).mapToDouble(i -> 100 + i).toArray();
        assertThat(Indicators.macd(up).dif()[59]).isPositive();
    }

    @Test
    void kdjAndAtr() {
        var bars = IntStream.range(0, 20).mapToObj(i -> new Bar(LocalDate.of(2025, 1, 1).plusDays(i), 10, 12, 8, 12, 1)).toList();
        // RSV 恒为 100，首个 K = 50×2/3 + 100/3
        assertThat(Indicators.kdj(bars).k()[8]).isCloseTo(66.667, within(0.001));
        assertThat(Indicators.atr(bars, 14)[19]).isCloseTo(4, within(1e-9));
    }
}
