package com.ruoyi.common.core.redis;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 本地内存缓存实现（app.session.store=memory 时启用，无需 Redis 即可运行）
 */
public class InMemoryCacheStore implements CacheStore {

    private record Entry(Object value, long expireAtMillis) {
        boolean expired() {
            return expireAtMillis > 0 && System.currentTimeMillis() > expireAtMillis;
        }
    }

    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    @Override
    public void set(String key, Object value, long timeout, TimeUnit unit) {
        long expireAt = timeout > 0 ? System.currentTimeMillis() + unit.toMillis(timeout) : -1L;
        store.put(key, new Entry(value, expireAt));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(String key, Class<T> type) {
        Entry entry = store.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.expired()) {
            store.remove(key);
            return null;
        }
        if (type.isInstance(entry.value())) {
            return (T) entry.value();
        }
        return null;
    }

    @Override
    public void delete(String key) {
        store.remove(key);
    }

    @Override
    public boolean hasKey(String key) {
        Entry entry = store.get(key);
        if (entry == null) {
            return false;
        }
        if (entry.expired()) {
            store.remove(key);
            return false;
        }
        return true;
    }
}
