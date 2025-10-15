package com.osheake.review.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.osheake.review.domain.Revicew;
import com.osheake.review.mapper.RevicewMapper;
import com.osheake.review.service.ReviewService;
import org.springframework.stereotype.Service;

@Service
public class RevicewServiceImpl extends ServiceImpl<RevicewMapper, Revicew> implements ReviewService {
}
