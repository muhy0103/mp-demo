package com.hmall.cart.domain.dto;

import lombok.Data;

/**
 * 新增购物车商品表单
 */
@Data
public class CartFormDTO {

    private Long itemId;

    private String name;

    private String spec;

    /**
     * 价格，单位：分
     */
    private Integer price;

    private String image;
}
