package com.hmall.cart.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmall.cart.domain.dto.CartFormDTO;
import com.hmall.api.dto.ItemDTO;
import com.hmall.api.client.ItemClient;
import com.hmall.cart.config.ItemCallProtection;
import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.Tracer;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import com.hmall.cart.domain.po.Cart;
import com.hmall.cart.domain.vo.CartVO;
import com.hmall.cart.mapper.CartMapper;
import com.hmall.cart.service.ICartService;
import com.hmall.common.exception.BizIllegalException;
import com.hmall.common.utils.BeanUtils;
import com.hmall.common.utils.CollUtils;
import com.hmall.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl extends ServiceImpl<CartMapper, Cart> implements ICartService {

    private final ItemClient items;
    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public void addItem2Cart(CartFormDTO cartFormDTO) {
        Long userId = UserContext.requireUser();
        if (cartFormDTO.getItemId() == null) throw new BizIllegalException("请选择商品");
        // Serialize the limit check and insert for each cart, even when initially empty.
        jdbc.update("INSERT IGNORE INTO cart_owner(user_id) VALUES (?)", userId);
        jdbc.queryForObject("SELECT user_id FROM cart_owner WHERE user_id=? FOR UPDATE", Long.class, userId);

        // 2.判断购物车中是否已经存在该商品
        if (checkItemExists(cartFormDTO.getItemId(), userId)) {
            // 2.1.存在，则数量 + 1
            baseMapper.updateNum(cartFormDTO.getItemId(), userId);
            return;
        }

        // 2.2.不存在，判断购物车是否已满
        checkCartsFull(userId);

        // 3.新增购物车条目
        // 3.1.转换 PO
        List<ItemDTO> current = items.queryItemByIds(List.of(cartFormDTO.getItemId()));
        if (current.isEmpty() || !Integer.valueOf(1).equals(current.get(0).getStatus())) {
            throw new BizIllegalException("商品已下架");
        }
        Cart cart = BeanUtils.copyBean(current.get(0), Cart.class);
        cart.setId(null);
        cart.setItemId(cartFormDTO.getItemId());
        cart.setNum(1);
        // 3.2.保存当前用户
        cart.setUserId(userId);
        // 3.3.保存到数据库
        save(cart);
    }

    @Override
    public List<CartVO> queryMyCarts() {
        // 1.获取登录用户
        Long userId = UserContext.requireUser();
        // 2.查询我的购物车列表
        List<Cart> carts = lambdaQuery().eq(Cart::getUserId, userId).list();
        if (CollUtils.isEmpty(carts)) {
            return CollUtils.emptyList();
        }

        // 3.转换 VO
        List<CartVO> vos = BeanUtils.copyList(carts, CartVO.class);

        // 4.处理 VO 中的商品信息（远程调用商品服务）
        handleCartItems(vos);

        // 5.返回
        return vos;
    }

    /**
     * 远程调用 item-service，把商品的最新价格、状态、库存回填到购物车 VO
     */
    private void handleCartItems(List<CartVO> vos) {
        // 1.获取商品id
        Set<Long> itemIds = vos.stream().map(CartVO::getItemId).collect(Collectors.toSet());
        List<ItemDTO> items;
        Entry entry = null;
        try {
            entry = SphU.entry(ItemCallProtection.RESOURCE);
            items = this.items.queryItemByIds(itemIds);
        } catch (BlockException limited) {
            log.debug("商品查询受到 Sentinel 保护，返回购物车快照");
            return;
        } catch (RuntimeException unavailable) {
            if (entry != null) Tracer.traceEntry(unavailable, entry);
            log.warn("商品查询暂不可用，返回购物车快照", unavailable);
            return;
        } finally {
            if (entry != null) entry.exit();
        }
        if (CollUtils.isEmpty(items)) {
            return;
        }
        // 3.转为 id 到 item 的 map
        Map<Long, ItemDTO> itemMap = items.stream()
                .collect(Collectors.toMap(ItemDTO::getId, Function.identity()));
        // 4.写入 VO
        for (CartVO v : vos) {
            ItemDTO item = itemMap.get(v.getItemId());
            if (item == null) {
                continue;
            }
            v.setNewPrice(item.getPrice());
            v.setStatus(item.getStatus());
            v.setStock(item.getStock());
        }
    }

    @Override
    public void removeByItemIds(Collection<Long> itemIds) {
        Long userId = UserContext.requireUser();
        // 1.构建删除条件，userId 和 itemId
        QueryWrapper<Cart> queryWrapper = new QueryWrapper<>();
        queryWrapper.lambda()
                .eq(Cart::getUserId, userId)
                .in(Cart::getItemId, itemIds);
        // 2.删除
        remove(queryWrapper);
    }

    private void checkCartsFull(Long userId) {
        long count = lambdaQuery().eq(Cart::getUserId, userId).count();
        if (count >= 10) {
            throw new BizIllegalException(StrUtil.format("用户购物车最多只能有{}件商品", 10));
        }
    }

    private boolean checkItemExists(Long itemId, Long userId) {
        long count = lambdaQuery()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getItemId, itemId)
                .count();
        return count > 0;
    }
}
