package com.anxun.safetyloop.cache;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 内存实现（本地开发期使用）。
 * 局限：多实例不共享、重启丢失——所以它只用于开发环境，上线必须换 RedisCacheService。
 */
@Service
@ConditionalOnProperty(name = "app.cache.type", havingValue = "local", matchIfMissing = true)
public class LocalCacheService implements CacheService {

    private record Entry(String value, long expireAtMillis) {
        boolean expired() {
            return System.currentTimeMillis() > expireAtMillis;
        }
    }

    private final Map<String, Entry> store = new ConcurrentHashMap<>();
    private final Map<String, AtomicLong> counters = new ConcurrentHashMap<>();

    @Override
    public void set(String key, String value, Duration ttl) {
        store.put(key, new Entry(value, System.currentTimeMillis() + ttl.toMillis()));
    }

    @Override
    public String get(String key) {
        Entry e = store.get(key);
        if (e == null) {
            return null;
        }
        if (e.expired()) {
            store.remove(key);
            return null;
        }
        return e.value();
    }

    @Override
    public boolean exists(String key) {
        return get(key) != null;
    }

    @Override
    public void delete(String key) {
        store.remove(key);
        counters.remove(key);
    }

    @Override
    public long increment(String key, Duration ttl) {
        // 简化实现：进程内计数，不做逐日过期细分；上线由 Redis 的 INCR + EXPIRE 承担
        return counters.computeIfAbsent(key, k -> new AtomicLong(0)).incrementAndGet();
    }

    @Override
    public boolean setIfAbsent(String key, String value, Duration ttl) {
        Entry fresh = new Entry(value, System.currentTimeMillis() + ttl.toMillis());
        Entry existing = store.putIfAbsent(key, fresh);
        if (existing == null) {
            return true;
        }
        // 已过期的那条不算"存在"，用 replace 原子替换（replace 会校验旧值，被别的线程换过就失败）
        if (existing.expired()) {
            return store.replace(key, existing, fresh);
        }
        return false;
    }
}
