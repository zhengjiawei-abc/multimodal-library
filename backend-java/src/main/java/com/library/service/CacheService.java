package com.library.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 缓存服务 - 使用Redis
 *
 * 缓存属于性能优化层，任何 Redis 异常（连接失败、鉴权失败等）都不应影响核心业务。
 * 因此所有 Redis 操作都包裹在 try/catch 中，失败时安全降级：读取返回 null（回源数据库），
 * 写入/删除静默忽略。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 获取JSON对象
     */
    public <T> T getJson(String key, Class<T> clazz) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return null;
            }
            return objectMapper.readValue(value, clazz);
        } catch (Exception e) {
            log.warn("缓存读取失败，降级回源: key={}, err={}", key, e.getMessage());
            return null;
        }
    }

    /**
     * 获取JSON对象 - 支持TypeReference
     */
    public <T> T getJson(String key, com.fasterxml.jackson.core.type.TypeReference<T> typeReference) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return null;
            }
            return objectMapper.readValue(value, typeReference);
        } catch (Exception e) {
            log.warn("缓存读取失败，降级回源: key={}, err={}", key, e.getMessage());
            return null;
        }
    }

    /**
     * 设置JSON对象
     */
    public void setJson(String key, Object value, long ttlSeconds) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, json, ttlSeconds, TimeUnit.SECONDS);
        } catch (JsonProcessingException e) {
            log.warn("缓存序列化失败: key={}, err={}", key, e.getMessage());
        } catch (Exception e) {
            log.warn("缓存写入失败，忽略: key={}, err={}", key, e.getMessage());
        }
    }

    /**
     * 删除缓存
     */
    public void delete(String key) {
        try {
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("缓存删除失败，忽略: key={}, err={}", key, e.getMessage());
        }
    }

    /**
     * 检查键是否存在
     */
    public boolean exists(String key) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (Exception e) {
            log.warn("缓存查询失败，忽略: key={}, err={}", key, e.getMessage());
            return false;
        }
    }
}
