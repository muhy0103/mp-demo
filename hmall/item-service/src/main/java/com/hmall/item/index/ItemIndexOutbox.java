package com.hmall.item.index;

import lombok.RequiredArgsConstructor;
import io.seata.core.context.RootContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ItemIndexOutbox {
    private final JdbcTemplate jdbc;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(long itemId) {
        // 未变更过的初始数据使用修订号 1。
        jdbc.update("INSERT INTO item_index_outbox(item_id, revision, pending, global_xid) VALUES (?, 2, 1, ?) "
                + "ON DUPLICATE KEY UPDATE revision = revision + 1, pending = 1, global_xid = VALUES(global_xid)",
                itemId, RootContext.getXID());
    }
}
