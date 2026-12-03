package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.AdminOnly;
import com.huang.redblack.commen.constant.MerchantConstant;
import com.huang.redblack.commen.context.LoginUserHolder;
import com.huang.redblack.commen.result.PageVO;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.dto.AdminActionDTO;
import com.huang.redblack.pojo.dto.MerchantQueryDTO;
import com.huang.redblack.pojo.dto.MerchantSubmitDTO;
import com.huang.redblack.pojo.vo.MerchantSummaryVO;
import com.huang.redblack.service.MerchantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigInteger;

/**
 * 商家管理接口（仅管理员）
 */
@AdminOnly
@Tag(name = "商家管理")
@RestController
@RequestMapping("/api/qing/admin/merchants")
public class AdminMerchantController {

    @Autowired
    private MerchantService merchantService;

    @Operation(summary = "直建商家（直接上架）")
    @PostMapping
    public Result<BigInteger> create(@RequestBody MerchantSubmitDTO dto) {
        return Result.success(merchantService.adminCreate(dto, LoginUserHolder.require()));
    }

    @Operation(summary = "商家列表（全部状态，可按状态筛选）")
    @GetMapping
    public Result<PageVO<MerchantSummaryVO>> page(MerchantQueryDTO query) {
        return Result.success(merchantService.adminPage(query));
    }

    @Operation(summary = "待审核商家列表")
    @GetMapping("/pending")
    public Result<PageVO<MerchantSummaryVO>> pending(MerchantQueryDTO query) {
        query.setStatus(MerchantConstant.MERCHANT_PENDING);
        return Result.success(merchantService.adminPage(query));
    }

    @Operation(summary = "通过商家")
    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable BigInteger id) {
        merchantService.approve(id, LoginUserHolder.require());
        return Result.success("已通过", null);
    }

    @Operation(summary = "驳回商家")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable BigInteger id, @RequestBody AdminActionDTO dto) {
        merchantService.reject(id, dto.getReason(), LoginUserHolder.require());
        return Result.success("已驳回", null);
    }

    @Operation(summary = "下架商家")
    @PostMapping("/{id}/offline")
    public Result<Void> offline(@PathVariable BigInteger id) {
        merchantService.offline(id, LoginUserHolder.require());
        return Result.success("已下架", null);
    }
}
