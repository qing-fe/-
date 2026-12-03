package com.huang.redblack.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huang.redblack.pojo.entity.MerchantTag;

/**
 * 商家-标签关联 Mapper（联合主键表，只做 insert/delete/select）
 */
public interface MerchantTagMapper extends BaseMapper<MerchantTag> {
}
