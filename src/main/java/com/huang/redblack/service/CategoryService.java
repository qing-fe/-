package com.huang.redblack.service;

import com.huang.redblack.pojo.vo.CategoryVO;

import java.util.List;

/**
 * 商家分类 Service
 */
public interface CategoryService {

    /**
     * 启用中的分类列表（按 sort_order 升序）
     */
    List<CategoryVO> listEnabled();
}
