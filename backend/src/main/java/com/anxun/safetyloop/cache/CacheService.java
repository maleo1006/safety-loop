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

    /**
     * SETNX：key 不存在才写入，返回是否写入成功。
     * 用途：催办"一天只能一次"的限流、定时任务幂等。
     * 不用 get + set 拼：那中间有检查-写入间隙，并发下两个请求都能进去。
     */
    boolean setIfAbsent(String key, String value, Duration ttl);
}
