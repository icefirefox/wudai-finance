package com.wudaifinance.client.llm;

/** 一个文本模型。业务代码只依赖本接口，换模型只需改配置。 */
public interface LlmClient {

    /** 配置中使用的固定标识，如 "claude"。 */
    String id();

    /** 发送一段提示词，按 type 的结构返回结果。simple 表示摘要、分类这类简单任务，可以少用推理。 */
    <T> T complete(String system, String prompt, Class<T> type, boolean simple);
}
