package com.osheake.review.service.impl;

import com.osheake.review.domain.Review;
import com.osheake.review.service.RedisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class RedisServiceImpl implements RedisService {

    private RedisTemplate<String, Object> redisTemplate;

    private static final String REVIEW_KEY_PREFIX = "review:";// 缓存前缀
    private static final String LOCK_KEY_PREFIX = "lock:review:";// 锁前缀
    private static final long CACHE_EXPIRE_TIME = 24 * 60 * 60; // 24小时
    private static final long LOCK_EXPIRE_TIME = 5000; // 锁过期时间5秒

    public RedisServiceImpl(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * 缓存审核信息
     */
    @Override
    public void cacheReview(Review review) {
        try {
            String key = REVIEW_KEY_PREFIX + review.getId();
            //键key、值review、过期时间CACHE_EXPIRE_TIME、时间单位TimeUnit.SECONDS(国际标准单位)
            redisTemplate.opsForValue().set(key, review, CACHE_EXPIRE_TIME, TimeUnit.SECONDS);

        } catch (Exception e) {
            log.error("缓存审核信息失败", e);
        }
    }

    /**
     * 获取缓存的审核信息
     */
    public Review getCachedReview(Long id) {
        try {
            String key = REVIEW_KEY_PREFIX + id;
            Object cachedObject = redisTemplate.opsForValue().get(key);
            if (cachedObject == null) {
                return null; // 值不存在
            }
            //如果缓存的对象类型正确，则返回该对象
            if (cachedObject instanceof Review) {
                return (Review) cachedObject;
            }
            // 类型转换问题，记录日志并删除错误的缓存
            log.warn("缓存中的对象类型不正确，key: {}, actual type: {}", key, cachedObject.getClass().getName());
            redisTemplate.delete(key);
            return null;
        } catch (Exception e) {
            log.error("获取缓存审核信息失败, id: {}", id, e);
            // 发生异常时也尝试清理可能存在问题的缓存
            String key = REVIEW_KEY_PREFIX + id;
            redisTemplate.delete(key);
            return null;
        }
    }

    /**
     * 删除缓存
     */
    public void deleteReviewCache(Long id) {
        try {
            String key = REVIEW_KEY_PREFIX + id;
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.error("删除审核缓存失败, id: {}", id, e);
        }
    }

    /**
     * 获取分布式锁
     */
    public boolean acquireLock(Long id) {
        try {
            String lockKey = LOCK_KEY_PREFIX + id;
            //Boolean.TRUE.equals用于判断结果是否为true
            //setIfAbsent用于设置键值对，如果键不存在则设置成功，返回true，否则返回false，锁的核心保证只有一个key只有一个锁存在
            return Boolean.TRUE.equals(redisTemplate.opsForValue().setIfAbsent(lockKey, "LOCK", LOCK_EXPIRE_TIME, TimeUnit.MILLISECONDS));
        } catch (Exception e) {
            log.error("获取分布式锁失败, id: {}", id, e);
            return false;
        }
    }

    /**
     * 释放分布式锁
     */
    public void releaseLock(Long id) {
        try {
            String lockKey = LOCK_KEY_PREFIX + id;
            redisTemplate.delete(lockKey);
        } catch (Exception e) {
            log.error("释放分布式锁失败, id: {}", id, e);
        }
    }
}
