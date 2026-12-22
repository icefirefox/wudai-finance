package com.wudaifinance.market.client;

import com.wudaifinance.market.api.Bar;
import com.wudaifinance.market.entity.Instrument;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 随机生成的模拟行情，与任何真实证券无关。 */
@Component
public class DemoMarketDataProvider implements MarketDataProvider {
    @Override
    public String id() {
        return "demo";
    }

    @Override
    public List<Bar> fetchDaily(Instrument instrument) {
        Random r = new Random(instrument.getSymbol().hashCode());
        double price = 20 + r.nextInt(180), drift = 0;
        LocalDate end = LocalDate.now(ZoneOffset.UTC).minusDays(1);
        List<Bar> bars = new ArrayList<>();
        for (LocalDate d = LocalDate.of(2024, 1, 2); !d.isAfter(end); d = d.plusDays(1)) {
            if (d.getDayOfWeek() == DayOfWeek.SATURDAY || d.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            if (r.nextInt(25) == 0) drift = (r.nextDouble() - 0.47) * 0.012;
            double open = price * (1 + r.nextGaussian() * 0.004);
            double close = open * (1 + drift + r.nextGaussian() * 0.014);
            double high = Math.max(open, close) * (1 + Math.abs(r.nextGaussian()) * 0.006);
            double low = Math.min(open, close) * (1 - Math.abs(r.nextGaussian()) * 0.006);
            long volume = (long) (2_000_000 * (0.6 + r.nextDouble() + Math.abs(close / open - 1) * 40));
            bars.add(new Bar(d, round(open), round(high), round(low), round(close), volume));
            price = close;
        }
        return bars.subList(Math.max(0, bars.size() - 500), bars.size());
    }

    private static double round(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
