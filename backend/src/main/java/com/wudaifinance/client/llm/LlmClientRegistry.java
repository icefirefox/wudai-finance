package com.wudaifinance.client.llm;

import com.wudaifinance.config.properties.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 所有已启用的模型，以及依次尝试的顺序。 */
@Component
public class LlmClientRegistry {

    private static final Logger log = LoggerFactory.getLogger(LlmClientRegistry.class);

    private final Map<String, LlmClient> clients = new LinkedHashMap<>();
    private final AiProperties props;

    public LlmClientRegistry(List<LlmClient> clients, AiProperties props) {
        clients.forEach(c -> this.clients.put(c.id(), c));
        this.props = props;
        log.info("已启用的模型：{}", this.clients.keySet());
    }

    public boolean isEmpty() {
        return clients.isEmpty();
    }

    /** 默认模型在前，其后是配置的备用顺序，最后是其余已启用的模型。 */
    public List<LlmClient> chain() {
        Set<String> ids = new LinkedHashSet<>();
        ids.add(props.defaultModel());
        ids.addAll(props.fallback());
        ids.addAll(clients.keySet());
        return ids.stream().map(clients::get).filter(Objects::nonNull).toList();
    }
}
