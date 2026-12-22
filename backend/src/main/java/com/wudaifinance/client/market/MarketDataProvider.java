package com.wudaifinance.client.market;

import com.wudaifinance.entity.Instrument;
import com.wudaifinance.model.Bar;

import java.util.List;

/** 行情来源。接入新的数据商时实现本接口并注册为 Bean。 */
public interface MarketDataProvider {
    String id();

    /** 返回最近约两年的完整日线，按日期升序。 */
    List<Bar> fetchDaily(Instrument instrument);
}
