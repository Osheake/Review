package com.osheake.review.controller;

import com.osheake.review.RabbitMQ.ReviewMessage;
import com.osheake.review.domain.Review;
import com.osheake.review.domain.Status;
import com.osheake.review.service.ReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/review")
public class ReviewController {
    @Autowired
    private ReviewService reviewService;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    /**
     * 查询审核信息
     * @param id
     * @return
     */
    @GetMapping("/get/{id}")
    public Review getReview(@PathVariable Long id) {
        log.info("查询审核信息", id);
        return reviewService.getByIdWithCache(id);
    }

    /**
     * 添加审核信息
     * @param review
     * @return
     */
    @PostMapping("/post")
    public Boolean addReview(@RequestBody Review review) {

        log.info("添加审核信息", review);

        //1. 保存审核信息
        boolean result = reviewService.saveWithCache(review);

        if(result) {
            // 2. 构建审核消息
            ReviewMessage reviewMessage = new ReviewMessage();
            reviewMessage.setId(review.getId());
            reviewMessage.setImageUrl(review.getAddress());
            reviewMessage.setUploadTime(System.currentTimeMillis());

            // 3. 发送消息到RabbitMQ
            // "image.review.exchange" 是交换机名， "image.review.key" 是路由键
            rabbitTemplate.convertAndSend("image.review.exchange", "image.review.key", reviewMessage);
            log.info("发送审核消息成功", reviewMessage);
        }
        return result;
    }
    /**
     * 更新审核信息
     * @param id 审核ID
     * @param status 审核状态
     * @return
     */
    @PutMapping("/put")
    public Boolean updateReview(@RequestParam Long id, @RequestParam Status status) {
        log.info("更新审核信息，ID: {}, 状态: {}", id, status);
        Review review = new Review();
        review.setId(id);
        review.setStatus(status);
        return reviewService.updateWithCache(review);
    }


    /**
     * 删除审核信息
     * @param id
     * @return
     */
    @DeleteMapping("/delete/{id}")
    public Boolean deleteReview(@PathVariable Long id){
        log.info("删除审核信息", id);
        return reviewService.removeWithCache(id);
    }

}
