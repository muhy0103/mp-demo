USE hmall_demo_item;

-- 保留已确认的修订号，删除商品后仍可重建搜索端的删除标记。
CREATE TABLE IF NOT EXISTS item_index_outbox (
    item_id BIGINT NOT NULL PRIMARY KEY,
    revision BIGINT NOT NULL,
    global_xid VARBINARY(128) NULL,
    pending TINYINT(1) NOT NULL DEFAULT 1,
    INDEX idx_pending_id (pending, item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
