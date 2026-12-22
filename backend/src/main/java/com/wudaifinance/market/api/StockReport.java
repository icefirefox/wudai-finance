package com.wudaifinance.market.api;

import java.time.LocalDate;
import java.util.List;

/** 一只证券的日线、技术指标和识别到的形态。 */
public record StockReport(Long id, String symbol, String name, String exchange, String currency, boolean demo,
                          LocalDate asOf, List<Bar> bars, Lines lines, List<Signal> signals, List<Match> patterns) {

    /** tone 只描述指标状态：UP 偏强 / DOWN 偏弱 / FLAT 中性，不构成买卖建议。 */
    public record Signal(String label, String value, String tone, String note) {}

    public record Lines(Double[] ma5, Double[] ma10, Double[] ma20, Double[] ma60, Bollinger boll,
                        Macd macd, Double[] rsi14, Kdj kdj) {}

    public record Macd(Double[] dif, Double[] dea, Double[] hist) {}

    public record Bollinger(Double[] upper, Double[] middle, Double[] lower) {}

    public record Kdj(Double[] k, Double[] d, Double[] j) {}

    public enum Bias { BULLISH, BEARISH, NEUTRAL }

    /** 一个形态，从 start 开始，在 date 确认。 */
    public record Match(String code, String name, Bias bias, LocalDate start, LocalDate date, String detail) {}
}
