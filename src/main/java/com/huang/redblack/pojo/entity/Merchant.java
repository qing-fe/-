package com.huang.redblack.pojo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 商家表
 * <p>
 * 商家不是系统用户：不占 users 表，数据来自学生提交（PENDING）或管理员直建（APPROVED）。
 */
@TableName(value = "merchant")
@Data
public class Merchant {

    /** 主键 */
    @TableId(value = "id", type = IdType.AUTO)
    private BigInteger id;

    /** 商家名称 */
    @TableField(value = "name")
    private String name;

    /** 规范化名称（去空格转小写），用于重复检测 */
    @TableField(value = "normalized_name")
    private String normalizedName;

    /** 分类 category.id */
    @TableField(value = "category_id")
    private BigInteger categoryId;

    /** 地址 */
    @TableField(value = "address")
    private String address;

    /** 封面图 URL */
    @TableField(value = "cover_url")
    private String coverUrl;

    /** 简介 */
    @TableField(value = "description")
    private String description;

    /** 审核状态：0-待审核 1-已上架 2-已驳回 3-已下架 */
    @TableField(value = "status")
    private Integer status;

    /** 驳回原因（提交人可见） */
    @TableField(value = "reject_reason")
    private String rejectReason;

    /** 提交人 users.id（管理员直建时为管理员 ID） */
    @TableField(value = "submitted_by")
    private BigInteger submittedBy;

    /** 审核人 users.id */
    @TableField(value = "reviewed_by")
    private BigInteger reviewedBy;

    /** 审核时间 */
    @TableField(value = "reviewed_at")
    private LocalDateTime reviewedAt;

    /**
     * 已通过评论的半星总分（0.5星=1分）。
     * 冗余统计字段：与评论审核/隐藏/删除同事务增量维护，列表页免聚合查询。
     */
    @TableField(value = "score_sum_half")
    private Integer scoreSumHalf;

    /** 已通过评论数（冗余统计字段，维护方式同上） */
    @TableField(value = "review_count")
    private Integer reviewCount;

    /** 乐观锁版本号（@Version 需 MybatisPlusConfig 中注册乐观锁插件） */
    @Version
    @TableField(value = "version")
    private Integer version;

    @TableField(value = "created_at")
    private LocalDateTime createdAt;

    @TableField(value = "updated_at")
    private LocalDateTime updatedAt;

    /** 软删除时间（NULL 表示未删除；商家软删，评论物理删） */
    @TableField(value = "deleted_at")
    private LocalDateTime deletedAt;
}
