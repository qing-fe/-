package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商家分类表
 * <p>
 * 注意：Java 字段必须用驼峰（数据库列 snake_case 由 @TableField 声明）。
 * 因为 application.yaml 开启了 map-underscore-to-camel-case，下划线字段名会导致
 * 结果集映射不到（读出来恒为 null）。
 */
@TableName(value = "category")
@Data
public class Category {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 分类名称 */
    @TableField(value = "name")
    private String name;

    /** 排序权重，越小越靠前 */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    /** 状态：0-停用 1-启用 */
    @TableField(value = "status")
    private Integer status;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    private LocalDateTime updatedAt;
}
