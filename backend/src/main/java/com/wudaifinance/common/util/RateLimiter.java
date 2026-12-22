package com.wudaifinance.common.util;

import com.wudaifinance.common.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/** 固定窗口限流，计数存在本机内存；多实例部署时上限按实例数放大。 */
@Component
public class RateLimiter {
    private record Window(Instant resetAt, int count) {}

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

    public void check(String key, int limit, Duration period) {
        Instant now = Instant.now();
        if (windows.size() > 50_000) windows.values().removeIf(w -> w.resetAt().isBefore(now));
        Window w = windows.compute(key, (k, old) -> old == null || old.resetAt().isBefore(now)
                ? new Window(now.plus(period), 1) : new Window(old.resetAt(), old.count() + 1));
        if (w.count() > limit) throw new TooManyRequestsException("操作过于频繁，请稍后再试");
    }
}
