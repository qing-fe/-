package com.huang.redblack.pojo.vo;

import lombok.Data;

import java.math.BigInteger;
import java.time.LocalDateTime;

/**
 * 我提交的商家 VO（含审核状态与驳回原因）
 */
@Data
public class MyMerchantVO {

    private BigInteger id;

    private String name;

    private String categoryName;

    /** 审核状态：0-待审核 1-已上架 2-已驳回 3-已下架 */
    private Integer status;

    /** 驳回原因 */
    private String rejectReason;

    private LocalDateTime createdAt;
}
