package com.hmall.cart.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hmall.cart.domain.dto.CartFormDTO;
import com.hmall.cart.domain.po.Cart;
import com.hmall.cart.domain.vo.CartVO;

import java.util.Collection;
import java.util.List;

public interface ICartService extends IService<Cart> {

    /**
     * 添加商品到购物车
     */
    void addItem2Cart(CartFormDTO cartFormDTO);

    /**
     * 查询当前登录用户的购物车
     */
    List<CartVO> queryMyCarts();

    /**
     * 根据商品 id 集合删除当前用户购物车中的商品
     */
    void removeByItemIds(Collection<Long> itemIds);
}
