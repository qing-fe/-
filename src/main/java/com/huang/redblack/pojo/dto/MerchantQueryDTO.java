package com.huang.redblack.pojo.dto;

import lombok.Data;

import java.math.BigInteger;
import java.util.List;

/**
 * 商家列表查询条件
 * <p>
 * status 仅管理员列表接口使用；学生列表固定只看已上架。
 */
@Data
public class MerchantQueryDTO {

    /** 游标（第一页不传；格式见 API-PROTOCOL.md §7） */
    private String cursor;

    /** 每页条数（1~100） */
    private Integer pageSize = 10;

    /** 分类过滤 category.id */
    private BigInteger categoryId;

    /** 标签过滤 tag.id 列表（OR 语义：命中任一即可） */
    private List<BigInteger> tagIds;

    /** 关键词（模糊匹配商家名称 / 地址） */
    private String keyword;

    /** 排序字段：avgScore / reviewCount / createdAt（默认 avgScore） */
    private String sortField = "avgScore";

    /** 排序方向：asc / desc（默认 desc） */
    private String sortOrder = "desc";

    /** 状态过滤（仅管理员接口使用，学生接口忽略） */
    private Integer status;
}
