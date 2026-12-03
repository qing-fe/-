package com.huang.redblack.service;

import com.huang.redblack.pojo.vo.TagVO;

import java.util.List;

/**
 * 商家标签 Service
 */
public interface TagService {

    /**
     * 全部标签列表（方法名避开 ServiceImpl 继承的 list()）
     */
    List<TagVO> listAll();
}
