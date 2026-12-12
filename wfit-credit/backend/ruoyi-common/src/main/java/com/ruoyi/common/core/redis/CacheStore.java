package com.ruoyi.common.core.redis;

import java.util.concurrent.TimeUnit;

/**
 * 统一会话/限流缓存抽象：开发环境默认内存降级，生产环境切 Redis。
 */
public interface CacheStore {

    void set(String key, Object value, long timeout, TimeUnit unit);

    <T> T get(String key, Class<T> type);

    void delete(String key);

    boolean hasKey(String key);
}
