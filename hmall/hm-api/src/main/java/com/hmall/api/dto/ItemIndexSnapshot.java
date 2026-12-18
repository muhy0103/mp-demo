package com.hmall.api.dto;

import lombok.Getter;
import lombok.Setter;

/** 商品和索引修订号来自同一次数据库读取。 */
@Getter
@Setter
public class ItemIndexSnapshot extends ItemDTO {
    private long revision;
}
