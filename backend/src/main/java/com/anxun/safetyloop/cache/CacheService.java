package com.anxun.safetyloop.cache;

import java.time.Duration;

/**
 * 缓存抽象。
 * 本地开发期用内存实现（LocalCacheService），上线切 Redis 实现，
 * 业务代码只依赖这个接口，不感知底层是内存还是 Redis。
 * 决策背景见 docs/07 第 7 节。
 */
public interface CacheService {

    void set(String key, String value, Duration ttl);

    String get(String key);

    boolean exists(String key);

    void delete(String key);

    /** 原子自增，用于隐患单号等序列；不存在时从 1 开始。 */
    long increment(String key, Duration ttl);
}
