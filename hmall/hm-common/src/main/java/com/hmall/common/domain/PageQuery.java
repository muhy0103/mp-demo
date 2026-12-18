package com.hmall.common.domain;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.OrderItem;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;

/**
 * 通用分页查询参数
 */
@Data
public class PageQuery {

    private Integer pageNo = 1;

    private Integer pageSize = 10;

    private String sortBy;

    private Boolean isAsc = true;

    public <T> Page<T> toMpPage(OrderItem... orderItems) {
        Page<T> page = new Page<>(pageNo, pageSize);
        page.addOrder(orderItems);
        return page;
    }

    public <T> Page<T> toMpPage(String defaultSortBy, boolean isAsc) {
        Page<T> page = new Page<>(pageNo, pageSize);
        if (StrUtil.isNotBlank(sortBy)) {
            page.addOrder(isAsc ? OrderItem.asc(sortBy) : OrderItem.desc(sortBy));
        } else if (StrUtil.isNotBlank(defaultSortBy)) {
            page.addOrder(isAsc ? OrderItem.asc(defaultSortBy) : OrderItem.desc(defaultSortBy));
        }
        return page;
    }

    public <T> Page<T> toMpPageDefaultSortByCreateTimeDesc() {
        return toMpPage("create_time", false);
    }
}
