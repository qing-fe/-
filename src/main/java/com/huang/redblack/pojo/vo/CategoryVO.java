package com.huang.redblack.pojo.vo;

import lombok.Data;

import java.math.BigInteger;

/**
 * 分类 VO
 */
@Data
public class CategoryVO {

    private BigInteger id;

    private String name;

    private Integer sortOrder;
}
