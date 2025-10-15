package com.osheake.review.controller;

import com.osheake.review.domain.Revicew;
import com.osheake.review.service.ReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/review")
public class RevicewController {
    @Autowired
    private ReviewService reviewService;

    /**
     * 查询审核信息
     * @param id
     * @return
     */
    @GetMapping("/get/{id}")
    public Revicew getReview(@PathVariable Integer id) {
        log.info("查询审核信息", id);
        return reviewService.getById(id);
    }

    /**
     * 添加审核信息
     * @param revicew
     * @return
     */
    @PostMapping("/post")
    public Boolean addReview(@RequestBody Revicew revicew) {
        log.info("添加审核信息", revicew);
        return reviewService.save(revicew);
    }
    /**
     * 更新审核信息
     * @param revicew
     * @return
     */
    @PutMapping("/put")
    public Boolean updateReview(@RequestBody Revicew revicew){
        log.info("更新审核信息", revicew);
        return reviewService.updateById(revicew);
    }

    /**
     * 删除审核信息
     * @param id
     * @return
     */
    @DeleteMapping("/delete/{id}")
    public Boolean deleteReview(@PathVariable Integer id){
        log.info("删除审核信息", id);
        return reviewService.removeById(id);
    }

}
