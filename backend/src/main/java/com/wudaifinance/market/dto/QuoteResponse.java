package com.wudaifinance.market.dto;

import java.time.LocalDate;
import java.util.List;

public record QuoteResponse(Long id, String symbol, String exchange, String name, String currency, boolean demo, boolean watched,
                            LocalDate date, Double close, Double change, Double changePct, List<Double> spark) {
}
