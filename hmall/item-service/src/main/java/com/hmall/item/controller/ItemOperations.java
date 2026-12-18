package com.hmall.item.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmall.common.domain.PageDTO;
import com.hmall.common.exception.BadRequestException;
import com.hmall.item.domain.po.Item;
import com.hmall.item.service.IItemService;
import com.hmall.item.index.ItemIndexOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.TreeMap;

@RestController
@RequiredArgsConstructor
public class ItemOperations {
    private final IItemService items;
    private final JdbcTemplate jdbc;
    private final ItemIndexOutbox changes;

    @GetMapping("/items/page")
    public PageDTO<Item> page(@RequestParam(defaultValue = "1") int pageNo,
                              @RequestParam(defaultValue = "5") int pageSize,
                              @RequestParam(required = false) String name,
                              @RequestParam(required = false) String brand,
                              @RequestParam(required = false) String category,
                              @RequestParam(required = false) Integer status) {
        if (pageNo < 1 || pageSize < 1 || pageSize > 200) throw new BadRequestException("分页参数无效");
        LambdaQueryWrapper<Item> query = new LambdaQueryWrapper<Item>()
                .like(StringUtils.hasText(name), Item::getName, name)
                .eq(StringUtils.hasText(brand), Item::getBrand, brand)
                .eq(StringUtils.hasText(category), Item::getCategory, category)
                .eq(status != null, Item::getStatus, status)
                .orderByDesc(Item::getId);
        Page<Item> result = items.page(new Page<>(pageNo, pageSize), query);
        return new PageDTO<>(result.getTotal(), result.getPages(), result.getRecords());
    }

    @Transactional
    @PostMapping("/internal/items/stock")
    public void changeStock(@RequestBody Map<Long, Integer> deltas) {
        if (deltas.isEmpty()) throw new BadRequestException("商品明细不能为空");
        // Consistent lock order for concurrent multi-item orders.
        for (Map.Entry<Long, Integer> line : new TreeMap<>(deltas).entrySet()) {
            Integer delta = line.getValue();
            if (delta == null || delta == 0) throw new BadRequestException("数量无效");
            int changed = jdbc.update("UPDATE item SET stock=stock+? WHERE id=? AND stock+? >= 0 AND (? > 0 OR status=1)",
                    delta, line.getKey(), delta, delta);
            if (changed != 1) throw new BadRequestException("商品不可购买或库存不足");
            changes.record(line.getKey());
        }
    }
}
