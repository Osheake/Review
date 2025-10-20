package com.osheake.review.RabbitMQ;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // 定义审核队列
    @Bean
    public Queue imageReviewQueue() {
        return new Queue("image.review.queue", true); // true表示持久化
    }

    // 定义直连交换机
    @Bean
    public DirectExchange imageReviewExchange() {
        return new DirectExchange("image.review.exchange");
    }

    // 将队列绑定到交换机，并指定路由键
    @Bean
    public Binding bindingImageReview(Queue imageReviewQueue, DirectExchange imageReviewExchange) {
        return BindingBuilder.bind(imageReviewQueue)
                .to(imageReviewExchange)
                .with("image.review.key");
    }
}