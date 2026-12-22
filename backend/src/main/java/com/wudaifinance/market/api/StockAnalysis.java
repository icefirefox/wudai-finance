package com.wudaifinance.market.api;

public interface StockAnalysis {

    /** 证券不存在时抛出 NotFoundException。 */
    StockReport analyze(Long instrumentId);
}
