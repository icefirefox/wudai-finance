package com.wudaifinance.research.api;

/** 把行情、技术分析和资讯汇总成可以发送给用户的文字。 */
public interface Research {

    /** 围绕一个问题汇总资料；instrumentId 可为 null。AI 不可用时用规则模板。 */
    String answer(String question, Long instrumentId);

    /** 群发简报草稿；没有资讯时返回空字符串。 */
    String digest();
}
