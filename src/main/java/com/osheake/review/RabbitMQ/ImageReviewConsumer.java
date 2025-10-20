package com.osheake.review.RabbitMQ;

import com.osheake.review.config.Review;
import com.osheake.review.domain.Status;
import com.osheake.review.service.ReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class ImageReviewConsumer {

    @Autowired
    private ReviewService reviewService;

    /**
     * RabbitMQ消费者 - 只负责快速接收消息
     */
    @RabbitListener(queues = "image.review.queue")
    public void handleReviewMessage(ReviewMessage reviewMessage) {
        log.info("接收到审核消息: {}, 线程: {}", reviewMessage.getId(), Thread.currentThread().getName());

        // 立即提交给异步任务处理，不阻塞当前消费者线程
        asyncProcessImageReview(reviewMessage);

        log.info("消息已提交异步处理: {}", reviewMessage.getId());
    }

    /**
     * 异步处理图片审核 - 使用@Async线程池
     */
    @Async
    public void asyncProcessImageReview(ReviewMessage reviewMessage) {
        Long startTime = System.currentTimeMillis();
        String asyncThreadName = Thread.currentThread().getName();

        try {
            log.info("开始异步审核图片: {}, 异步线程: {}", reviewMessage.getImageUrl(), asyncThreadName);

            // 执行耗时的审核操作
            Boolean reviewResult = Review.isReview(reviewMessage.getImageUrl());

            reviewService.updateReviewStatus(reviewMessage.getId(), reviewResult ? Status.APPROVED : Status.REJECTED);

            Long costTime = System.currentTimeMillis() - startTime;
            log.info("异步审核完成: {}, 结果: {}, 耗时: {}ms, 线程: {}",
                    reviewMessage.getImageUrl(), reviewResult, costTime, asyncThreadName);

        } catch (Exception e) {
            log.error("异步审核处理异常: {}, 线程: {}, 错误: {}",
                    reviewMessage.getImageUrl(), asyncThreadName, e.getMessage(), e);
        }
    }
}