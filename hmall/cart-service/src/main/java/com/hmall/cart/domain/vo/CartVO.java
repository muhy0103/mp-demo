package com.hmall.cart.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 购物车条目 VO（比数据库多出商品的实时价格、状态、库存）
 */
@Data
public class CartVO {

    /**
     * 购物车条目id
     */
    private Long id;

    /**
     * 商品id
     */
    private Long itemId;

    /**
     * 购买数量
     */
    private Integer num;

    /**
     * 商品标题
     */
    private String name;

    /**
     * 商品动态属性键值集
     */
    private String spec;

    /**
     * 加入购物车时的价格，单位：分
     */
    private Integer price;

    /**
     * 商品最新价格，单位：分
     */
    private Integer newPrice;

    /**
     * 商品最新状态
     */
    private Integer status;

    /**
     * 商品最新库存
     */
    private Integer stock;

    /**
     * 商品图片
     */
    private String image;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}
