package com.wudaifinance.market.api;

import java.util.Map;

/** 证券目录。 */
public interface Instruments {

    /** 证券不存在时抛出 NotFoundException。 */
    InstrumentInfo require(Long id);

    /** 每只证券的显示名称：代码加名称。 */
    Map<Long, String> labels();
}
