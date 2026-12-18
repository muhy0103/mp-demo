package com.hmall.cart.controller;

import com.hmall.cart.domain.dto.CartFormDTO;
import com.hmall.cart.domain.po.Cart;
import com.hmall.common.utils.UserContext;
import com.hmall.common.exception.BadRequestException;
import com.hmall.cart.domain.vo.CartVO;
import com.hmall.cart.service.ICartService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/carts")
@RequiredArgsConstructor
public class CartController {

    private final ICartService cartService;

    @PostMapping
    public void addItem2Cart(@Valid @RequestBody CartFormDTO cartFormDTO) {
        cartService.addItem2Cart(cartFormDTO);
    }

    @PutMapping
    public void updateCart(@RequestBody Cart cart) {
        Long userId = UserContext.requireUser();
        if (cart.getId() == null || cart.getNum() == null || cart.getNum() < 1 || cart.getNum() > 9999) {
            throw new BadRequestException("购物车数量无效");
        }
        cartService.lambdaUpdate().eq(Cart::getId, cart.getId()).eq(Cart::getUserId, userId)
                .set(Cart::getNum, cart.getNum()).update();
    }

    @DeleteMapping("/{id}")
    public void deleteCartItem(@PathVariable("id") Long id) {
        cartService.lambdaUpdate().eq(Cart::getId, id).eq(Cart::getUserId, UserContext.requireUser()).remove();
    }

    @GetMapping
    public List<CartVO> queryMyCarts() {
        return cartService.queryMyCarts();
    }

    @DeleteMapping
    public void deleteCartItemByIds(@RequestParam("ids") List<Long> ids) {
        cartService.removeByItemIds(ids);
    }
}
