package com.osheake.review.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.osheake.review.domain.Review;
import com.osheake.review.domain.Status;
import com.osheake.review.mapper.ReviewMapper;
import com.osheake.review.service.RedisService;
import com.osheake.review.service.ReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class ReviewServiceImpl extends ServiceImpl<ReviewMapper, Review> implements ReviewService {

    @Autowired
    private RedisService redisService;

    /**
     * 根据ID查询审核信息（带缓存）
     */
    @Override
    public Review getByIdWithCache(Long id) {
        // 1. 先尝试从缓存获取
        Review cached = redisService.getCachedReview(id);
        if (cached != null) {
            log.info("从缓存获取审核信息, id: {}", id);
            return cached;
        }

        // 2. 获取分布式锁，防止缓存击穿
        boolean lockAcquired = redisService.acquireLock(id);
        if (!lockAcquired) {
            // 获取锁失败，直接查询数据库
            log.warn("获取锁失败，直接查询数据库, id: {}", id);
            return this.getById(id);
        }

        try {
            // 3. 双重检查，再次查看缓存
            cached = redisService.getCachedReview(id);
            if (cached != null) {
                return cached;
            }

            // 4. 查询数据库
            Review review = this.getById(id);
            if (review != null) {
                // 5. 异步写入缓存，也就新建线程执行这个任务，主线程执行下一个任务
                CompletableFuture.runAsync(() -> {
                    redisService.cacheReview(review);
                });
            }else{
                log.warn("未找到审核信息, id: {}", id);
            }
            return review;
        } finally {
            // 6. 释放锁
            redisService.releaseLock(id);
        }
    }

    /**
     * 保存审核信息（带缓存）
     */
    @Override
    public boolean saveWithCache(Review review) {
        boolean result = this.save(review);
        if (result) {
            // 异步缓存新数据
            CompletableFuture.runAsync(() -> {
                redisService.cacheReview(review);
            });
        }else {
            log.warn("保存审核信息失败, id: {}", review.getId());
        }
        return result;
    }

    /**
     * 更新审核信息（保证缓存一致性）
     */
    @Override
    public boolean updateWithCache(Review review) {
        boolean lockAcquired = false;
        long startTime = System.currentTimeMillis();
        long timeout = 2000; // 2秒超时
        // 循环等待获取锁，但设置超时限制
        while (System.currentTimeMillis() - startTime < timeout) {
            lockAcquired = redisService.acquireLock(review.getId());
            if (lockAcquired) {
                break;
            }
            try {
                Thread.sleep(100); // 等待100毫秒后重试
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("更新过程--获取锁过程中线程被中断");
            }
        }
        if (!lockAcquired) {
            log.warn("更新审核获取锁失败, id: {}", review.getId());
            return false;
        }
        try {
            boolean result = this.updateById(review);
            if (result) {
                // 异步删除缓存
                CompletableFuture.runAsync(() -> {
                    redisService.deleteReviewCache(review.getId());
                });
            }
            return result;
        } finally {
            redisService.releaseLock(review.getId());
        }
    }

    /**
     * 删除审核信息（保证缓存一致性）
     */
    @Override
    public boolean removeWithCache(Long id) {

        boolean lockAcquired = false;
        long startTime = System.currentTimeMillis();
        long timeout = 2000; // 2秒超时
        // 循环等待获取锁，但设置超时限制
        while (System.currentTimeMillis() - startTime < timeout) {
            lockAcquired = redisService.acquireLock(id);
            if (lockAcquired) {
                break;
            }
            try {
                Thread.sleep(100); // 等待100毫秒后重试
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("删除过程--获取锁过程中线程被中断");
            }
        }
        if (!lockAcquired) {
            log.warn("删除审核获取锁失败, id: {}",id);
            return false;
        }
        try {
            boolean result = this.removeById(id);
            if (result) {
                // 异步删除缓存
                CompletableFuture.runAsync(() -> {
                    redisService.deleteReviewCache(id);
                });
            }
            return result;
        } finally {
            redisService.releaseLock(id);
        }
    }

    /**
     * 更新审核状态（用于消息队列消费）
     */
    @Async
    public void updateReviewStatus(Long id, Status status) {
        // 获取锁
        boolean lockAcquired = redisService.acquireLock(id);
        if (!lockAcquired) {
            log.warn("更新审核状态获取锁失败, id: {}", id);
            return;
        }

        try {
            // 更新数据库
            Review review = new Review();
            review.setId(id);
            review.setStatus(status);
            review.setUpdateData(LocalDate.now());
            this.updateById(review);

            // 删除缓存，让下次查询重新加载
            redisService.deleteReviewCache(id);

            log.info("审核状态更新完成, id: {}, status: {}", id, status);
        } finally {
            // 释放锁
            redisService.releaseLock(id);
        }
    }
}
