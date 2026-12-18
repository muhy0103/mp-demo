package com.hmall.api.dto;

/** 队列消息是十进制商品 ID，消费者按 ID 读取最新提交的状态。 */
public final class ItemIndexQueue {
    public static final String NAME = "search.item.changed";

    private ItemIndexQueue() {}
}
