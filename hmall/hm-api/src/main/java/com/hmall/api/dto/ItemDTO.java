package com.hmall.api.dto;

import lombok.Data;

/**
 * 商品 DTO（对外返回，也用于购物车远程调用）
 */
@Data
public class ItemDTO {

    private Long id;

    private String name;

    /**
     * 价格（单位：分）
     */
    private Integer price;

    /**
     * 库存
     */
    private Integer stock;

    private String image;

    private String category;

    private String brand;

    private String spec;

    private Integer sold;

    private Integer commentCount;

    private Boolean isAD;

    /**
     * 商品状态：1 上架，2 下架，3 删除
     */
    private Integer status;
}
