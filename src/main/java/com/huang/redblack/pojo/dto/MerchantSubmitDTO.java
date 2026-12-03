package com.huang.redblack.pojo.dto;

import lombok.Data;

import java.math.BigInteger;
import java.util.List;

/**
 * 商家提交 / 管理员直建 入参
 * <p>
 * 学生提交 → 状态 PENDING；管理员直建 → 状态 APPROVED，同一个 DTO 两处复用。
 */
@Data
public class MerchantSubmitDTO {

    /** 商家名称（必填，1~100 字） */
    private String name;

    /** 分类 id（必填） */
    private BigInteger categoryId;

    /** 地址（选填，≤200 字） */
    private String address;

    /** 封面图 URL（选填） */
    private String coverUrl;

    /** 简介（选填，≤1000 字） */
    private String description;

    /** 标签 id 列表（选填，≤10 个） */
    private List<BigInteger> tagIds;
}
