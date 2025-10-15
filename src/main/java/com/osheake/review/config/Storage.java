package com.osheake.review.config;

import com.aliyun.oss.AliyunOSSDelete;
import com.aliyun.oss.AliyunOSSOperator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.io.File;
import java.nio.file.Files;

public class Storage {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Autowired
    private AliyunOSSOperator aliyunOSSOperator;
    @Autowired
    private AliyunOSSDelete aliyunOSSDelete;

    /*
    * 上传文件到Redis
    * @param file 文件
    * @param key Redis键值
    * @return
    */
    public String uploadFileToRedis(String key,String filePath) {
        //存储文件
        stringRedisTemplate.opsForValue().set(key, filePath);
        //回显文件地址
        String Path = stringRedisTemplate.opsForValue().get(key);
        return Path;
    }

    /*
     * 上传文件到Aliyun
     * @param file 文件
     * @param key 原始文件名
     * @return 文件访问地址
     */
    public String uploadFileToAliyun(File file, String originalFilename) {
        try {
            // 将File转换为byte[]
            byte[] fileContent = Files.readAllBytes(file.toPath());
            String Path = aliyunOSSOperator.upload(fileContent, originalFilename);
            return Path;
        } catch (Exception e) {
            // 异常处理
            throw new RuntimeException("文件上传失败", e);
        }
    }


    /*
    * 删除Redis文件地址
    * @param file
    * @return
    */
    public Boolean deleteFileRedis(String key) {
        Boolean delete = stringRedisTemplate.delete(key);
        return delete;
    }

    /*
    * 删除阿里云文件
    * @param file
    * @return
    */
    public Boolean deleteFileAliyun(String address){
        try {
            aliyunOSSDelete.delete(address);
            return true;
        } catch (Exception e) {
            throw new RuntimeException("文件删除失败", e);
        }
    }

}
