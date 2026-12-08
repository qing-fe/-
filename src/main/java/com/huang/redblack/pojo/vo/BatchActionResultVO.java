package com.huang.redblack.pojo.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigInteger;
import java.util.List;

/**
 * 批量操作结果 VO（部分成功场景）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchActionResultVO {

    /** 成功条数 */
    private int successCount;

    /** 失败明细 */
    private List<FailureItem> failures;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FailureItem {
        /** 评论 id */
        private BigInteger id;

        /** 失败原因 */
        private String reason;
    }
}
