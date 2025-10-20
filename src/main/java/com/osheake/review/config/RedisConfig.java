package com.osheake.review.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    //RedisConnectionFactory是Redis连接工厂，用于创建Redis连接
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        //1、创建RedisTemplate对象
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        //2、设置RedisConnectionFactory
        template.setConnectionFactory(connectionFactory);

        // 创建ObjectMapper并注册JavaTimeModule以支持Java 8时间类型
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());

        // 创建支持Java 8时间类型的序列化器
        GenericJackson2JsonRedisSerializer jsonRedisSerializer = new GenericJackson2JsonRedisSerializer(objectMapper);

        // 使用能够识别 @JsonFormat 注解的序列化器
        //设置键值对的序列化器
        template.setKeySerializer(RedisSerializer.string());
        //设置值序列化器
        template.setValueSerializer(jsonRedisSerializer);
        //设置键序列化器
        template.setHashKeySerializer(RedisSerializer.string());
        //设置值序列化器
        template.setHashValueSerializer(jsonRedisSerializer);

        //5、返回RedisTemplate对象
        template.afterPropertiesSet();
        return template;
    }
}