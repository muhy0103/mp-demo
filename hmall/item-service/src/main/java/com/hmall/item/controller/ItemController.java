package com.hmall.item.controller;

import com.hmall.common.utils.BeanUtils;
import com.hmall.api.dto.ItemDTO;
import com.hmall.item.domain.po.Item;
import com.hmall.item.service.IItemService;
import com.hmall.item.index.ItemIndexOutbox;
import io.seata.spring.annotation.GlobalLock;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/items")
@RequiredArgsConstructor
public class ItemController {

    private final IItemService itemService;
    private final ItemIndexOutbox indexOutbox;

    /**
     * 购物车服务远程调用的目标接口
     */
    @GetMapping
    public List<ItemDTO> queryItemByIds(@RequestParam("ids") List<Long> ids) {
        return itemService.queryItemByIds(ids);
    }

    @GetMapping("/{id}")
    public ItemDTO queryItemById(@PathVariable("id") Long id) {
        return BeanUtils.copyBean(itemService.getById(id), ItemDTO.class);
    }

    @PostMapping
    @GlobalLock
    @Transactional
    public void saveItem(@RequestBody ItemDTO item) {
        Item po = BeanUtils.copyBean(item, Item.class);
        if (itemService.save(po)) {
            indexOutbox.record(po.getId());
        }
    }

    @PutMapping("/status/{id}/{status}")
    @GlobalLock
    @Transactional
    public void updateItemStatus(@PathVariable("id") Long id, @PathVariable("status") Integer status) {
        Item item = new Item();
        item.setId(id);
        item.setStatus(status);
        if (itemService.updateById(item)) {
            indexOutbox.record(id);
        }
    }

    @PutMapping
    @GlobalLock
    @Transactional
    public void updateItem(@RequestBody ItemDTO item) {
        Item po = BeanUtils.copyBean(item, Item.class);
        // 商品状态只能通过单独的接口修改
        po.setStatus(null);
        if (itemService.updateById(po)) {
            indexOutbox.record(po.getId());
        }
    }

    @DeleteMapping("/{id}")
    @GlobalLock
    @Transactional
    public void deleteItemById(@PathVariable("id") Long id) {
        if (itemService.removeById(id)) {
            indexOutbox.record(id);
        }
    }
}
