package com.huang.redblack.controller;

import com.huang.redblack.commen.annotation.StudentOnly;
import com.huang.redblack.commen.result.Result;
import com.huang.redblack.pojo.vo.CategoryVO;
import com.huang.redblack.service.CategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家分类接口（需学生登录）
 */
@StudentOnly
@Tag(name = "分类")
@RestController
@RequestMapping("/api/qing/categories")
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    @Operation(summary = "分类列表")
    @GetMapping
    public Result<List<CategoryVO>> list() {
        return Result.success(categoryService.listEnabled());
    }
}
