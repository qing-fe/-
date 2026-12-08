package com.huang.redblack.pojo.dto;

import lombok.Data;

import java.math.BigInteger;
import java.util.List;

/**
 * 管理员批量审核入参
 */
@Data
public class ReviewBatchActionDTO {

    /** 评论 id 列表（至少 1 条，最多 100 条） */
    private List<BigInteger> ids;

    /** 驳回原因（批量驳回时必填；批量通过/隐藏忽略） */
    private String reason;
}
