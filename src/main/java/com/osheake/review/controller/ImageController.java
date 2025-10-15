package com.osheake.review.controller;

import com.aliyun.oss.AliyunOSSDelete;
import com.aliyun.oss.AliyunOSSOperator;
import com.osheake.review.config.CustomZIP;
import org.apache.ibatis.annotations.Delete;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

@RestController
@RequestMapping("/image")
public class ImageController {

    @Autowired
    private AliyunOSSOperator aliyunOSSOperator;
    @Autowired
    private AliyunOSSDelete aliyunOSSDelete;

    /**
     * 上传图片到Aliyun OSS
     * MultipartFile类为文件上传的参数类型
     * File类为文件操作的参数类型
     * @param file 图片文件
     * @return 图片访问地址
     */
    @GetMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file) {
        try {
            // 直接获取文件字节数据，不进行压缩
            byte[] fileContent = file.getBytes();

            // 直接上传原始文件
            return aliyunOSSOperator.upload(fileContent, file.getOriginalFilename());
        } catch (Exception e) {
            return "上传失败: " + e.getMessage();
        }
    }

    @DeleteMapping("/delete")
    public String delete(@RequestParam("file") String fileName) {
        try {
            aliyunOSSDelete.delete(fileName);
            return "删除成功";
        } catch (Exception e) {
            return "删除失败: " + e.getMessage();
        }
    }

}
