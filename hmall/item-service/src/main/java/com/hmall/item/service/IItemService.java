package com.hmall.item.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.hmall.api.dto.ItemDTO;
import com.hmall.item.domain.po.Item;

import java.util.Collection;
import java.util.List;

public interface IItemService extends IService<Item> {

    /**
     * 根据 id 集合批量查询商品
     */
    List<ItemDTO> queryItemByIds(Collection<Long> ids);
}
