package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商家标签表
 * <p>
 * 注意：Java 字段驼峰，列名由 @TableField 声明（同上，避免驼峰映射失效）。
 */
@TableName(value = "tag")
@Data
public class Tag {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 标签名（唯一） */
    @TableField(value = "name")
    private String name;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;
}
