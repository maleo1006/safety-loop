package com.anxun.safetyloop.cache;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * Redis 实现（虚拟机 CentOS 7 上的 Redis 实例）。
 * 通过 app.cache.type=redis 启用；业务代码只依赖 CacheService，切换实现不需要改动调用方。
 */
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.cache.type", havingValue = "redis")
public class RedisCacheService implements CacheService {

    private final StringRedisTemplate redisTemplate;

    @Override
    public void set(String key, String value, Duration ttl) {
        redisTemplate.opsForValue().set(key, value, ttl);
    }

    @Override
    public String get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    @Override
    public boolean exists(String key) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    @Override
    public void delete(String key) {
        redisTemplate.delete(key);
    }

    /**
     * INCR + 首次设置过期时间。
     * 注意：先把过期时间设上再自增也能工作，但高并发下 increment 与 expire 非原子，
     * 极端情况会出现"永不过期的计数器"。这里用"自增结果为 1 时补 expire"的写法，
     * 代价是极小概率过期时间被漏设，换来的是不会每次调用都多一次网络往返。
     */
    @Override
    public long increment(String key, Duration ttl) {
        Long value = redisTemplate.opsForValue().increment(key);
        if (value != null && value == 1L) {
            redisTemplate.expire(key, ttl);
        }
        return value == null ? 0L : value;
    }

    @Override
    public boolean setIfAbsent(String key, String value, Duration ttl) {
        Boolean ok = redisTemplate.opsForValue().setIfAbsent(key, value, ttl);
        return Boolean.TRUE.equals(ok);
    }
}
