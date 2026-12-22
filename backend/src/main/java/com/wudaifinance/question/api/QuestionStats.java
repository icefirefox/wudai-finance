package com.wudaifinance.question.api;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

public interface QuestionStats {

    /** 待处理的提问数。 */
    long open();

    /** 按 zone 的日期统计每天的提问数，没有提问的日期不出现。 */
    Map<LocalDate, Long> askedPerDay(LocalDate since, ZoneId zone);
}
