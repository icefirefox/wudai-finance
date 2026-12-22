package com.wudaifinance.ai.api;

import org.springframework.core.io.Resource;

import java.util.Map;

/** 大模型的统一入口。提示词和返回结构由调用的模块自己定义。 */
public interface AiGenerator {

    /** 至少启用了一个模型。 */
    boolean enabled();

    /**
     * 用提示词模板生成结构化结果；所有模型都失败时抛出异常。
     *
     * @param simple 任务简单，可以用较低的推理强度
     */
    <T> T generate(Resource template, Map<String, Object> variables, Class<T> type, boolean simple);
}
