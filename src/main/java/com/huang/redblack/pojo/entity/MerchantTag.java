package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商家-标签关联表（联合主键 merchant_id + tag_id）
 * <p>
 * MyBatis-Plus 不支持联合主键自动维护，本表只做 insert/delete/select，
 * 不使用 updateById / selectById。
 */
@TableName(value = "merchant_tag")
@Data
public class MerchantTag {

    /** 商家 merchant.id */
    @TableField(value = "merchant_id")
    private BigInteger merchantId;

    /** 标签 tag.id */
    @TableField(value = "tag_id")
    private BigInteger tagId;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;
}
