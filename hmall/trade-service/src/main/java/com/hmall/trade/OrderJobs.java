package com.hmall.trade;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderJobs {
    private final JdbcTemplate db;
    private final OrderService orders;
    private final OrderOutbox outbox;

    @Scheduled(fixedDelayString = "${hm.event-poll-ms:1000}")
    public void publishPending() {
        for (long id : db.queryForList("select id from trade_outbox order by id limit 50", Long.class)) {
            try {
                outbox.publish(id);
            } catch (Exception e) {
                log.warn("订单事件 {} 暂未投递，将重试", id, e);
                break;
            }
        }
    }

    // Recovers overdue orders even if RabbitMQ was unavailable during dead-letter routing.
    @Scheduled(fixedDelayString = "${hm.expiry-scan-ms:15000}")
    public void recoverExpired() {
        for (long id : db.queryForList("select id from trade_order where status=1 and expire_time<=current_timestamp(6) "
                + "order by expire_time,id limit 100", Long.class)) {
            try {
                orders.cancelIfExpired(id);
            } catch (RuntimeException e) {
                log.warn("订单 {} 暂未完成超时处理，将重试", id, e);
            }
        }
    }
}
