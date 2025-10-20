package com.osheake.review.RabbitMQ;

import lombok.Data;

import java.io.Serializable;

@Data
public class ReviewMessage implements Serializable {
    private Long id;
    private String imageUrl;     // 图片地址
    private Long uploadTime;     // 上传时间
}
