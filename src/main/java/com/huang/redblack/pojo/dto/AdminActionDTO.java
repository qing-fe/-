package com.huang.redblack.pojo.dto;

import lombok.Data;

/**
 * 管理员审核动作入参（驳回等需要携带原因的场景）
 */
@Data
public class AdminActionDTO {

    /** 原因（驳回时必填，≤200 字） */
    private String reason;
}
