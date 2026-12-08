package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.AdminOnly;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.dto.AdminActionDTO;
import com.huang.redblack.pojo.dto.ReviewBatchActionDTO;
import com.huang.redblack.pojo.vo.BatchActionResultVO;
import com.huang.redblack.pojo.vo.ReviewVO;
import com.huang.redblack.service.MerchantReviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;

/**
 * 评论审核接口（仅管理员）
 */
@AdminOnly
@Tag(name = "评论审核")
@RestController
@RequestMapping("/api/qing/admin/reviews")
public class AdminReviewController {

    @Autowired
    private MerchantReviewService merchantReviewService;

    @Operation(summary = "评论列表（可按状态筛选，游标分页）")
    @GetMapping
    public Result<PageVO<ReviewVO>> page(@RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) String cursor,
                                         @RequestParam(required = false) Integer pageSize) {
        return Result.success(merchantReviewService.adminPage(status, cursor, pageSize));
    }

    @Operation(summary = "待审核评论列表（游标分页）")
    @GetMapping("/pending")
    public Result<PageVO<ReviewVO>> pending(@RequestParam(required = false) String cursor,
                                            @RequestParam(required = false) Integer pageSize) {
        return Result.success(merchantReviewService.adminPage(
                MerchantConstant.REVIEW_PENDING, cursor, pageSize));
    }

    @Operation(summary = "通过评论")
    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable BigInteger id) {
        merchantReviewService.approve(id, LoginUserHolder.require());
        return Result.success("已通过", null);
    }

    @Operation(summary = "驳回评论")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable BigInteger id, @RequestBody AdminActionDTO dto) {
        merchantReviewService.reject(id, dto.getReason(), LoginUserHolder.require());
        return Result.success("已驳回", null);
    }

    @Operation(summary = "隐藏评论（已通过的违规内容）")
    @PostMapping("/{id}/hide")
    public Result<Void> hide(@PathVariable BigInteger id) {
        merchantReviewService.hide(id, LoginUserHolder.require());
        return Result.success("已隐藏", null);
    }

    // ==================== 批量审核 ====================

    @Operation(summary = "批量通过评论")
    @PostMapping("/batch/approve")
    public Result<BatchActionResultVO> approveBatch(@RequestBody ReviewBatchActionDTO dto) {
        return Result.success(merchantReviewService.approveBatch(dto.getIds(), LoginUserHolder.require()));
    }

    @Operation(summary = "批量驳回评论")
    @PostMapping("/batch/reject")
    public Result<BatchActionResultVO> rejectBatch(@RequestBody ReviewBatchActionDTO dto) {
        return Result.success(merchantReviewService.rejectBatch(dto.getIds(), dto.getReason(), LoginUserHolder.require()));
    }

    @Operation(summary = "批量隐藏评论")
    @PostMapping("/batch/hide")
    public Result<BatchActionResultVO> hideBatch(@RequestBody ReviewBatchActionDTO dto) {
        return Result.success(merchantReviewService.hideBatch(dto.getIds(), LoginUserHolder.require()));
    }
}
