package com.osheake.review.domain;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Status {
    /**
     * 待审核
     */
    PENDING("PENDING"),
    /**
     * 审核通过
     */
    APPROVED("APPROVED"),
    /**
     * 审核未通过
     */
    REJECTED("REJECTED");

    /**
     * 数据库中存储的值
     * @EnumValue 注解表示该字段是枚举与数据库交互时使用的值
     * MyBatis-Plus会根据此注解将枚举转换为对应的数据库值进行存储和查询
     */
    @EnumValue
    /**
     * JSON序列化时使用的值
     * @JsonValue 注解表示在JSON序列化时使用该字段的值而不是枚举名称
     * 这样可以控制API接口返回的枚举值格式
     */
    @JsonValue
    private final String value;

    /**
     * 构造函数，为每个枚举实例分配对应的字符串值
     * @param value 枚举实例在数据库和JSON中表示的值
     */
    Status(String value) {
        this.value = value;
    }

    /**
     * 获取枚举实例的值
     * @return 枚举实例在数据库和JSON中表示的值
     */
    public String getValue() {
        return value;
    }
}
