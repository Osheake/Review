package com.osheake.review.service;

import com.osheake.review.domain.Review;
import org.springframework.stereotype.Service;

@Service
public interface RedisService {

    /**
     * 缓存审核相关信息
     */
    void cacheReview(Review review);

    /**
     * 获取图片审核相关信息
     */
    Review getCachedReview(Long id) ;

    /**
     * 删除图片审核相关信息
     */
    void deleteReviewCache(Long id);

    /**
     * 获取分布式锁
     */
    boolean acquireLock(Long id);

    /**
     * 释放分布式锁
     */
    void releaseLock(Long id);

}
