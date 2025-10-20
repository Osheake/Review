package com.osheake.review.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.osheake.review.domain.Review;
import com.osheake.review.domain.Status;
import org.springframework.stereotype.Service;

import java.io.Serializable;

@Service
public interface ReviewService extends IService<Review> {

    Review getByIdWithCache(Long id);

    boolean saveWithCache(Review revicew);

    boolean updateWithCache(Review revicew);

    boolean removeWithCache(Long id);

    void updateReviewStatus(Long id, Status status);

}
