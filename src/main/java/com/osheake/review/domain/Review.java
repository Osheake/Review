package com.osheake.review.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Review implements Serializable {
    /**
     * 审核ID
     */
    private Long id;
    
    /**
     * 审核状态
     */
    private Status status = Status.PENDING;
    
    /**
     * 审核图片地址
     */
    private String address;
    
    /**
     * 创建日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate createData;
    
    /**
     * 更新日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate updateData;
}

