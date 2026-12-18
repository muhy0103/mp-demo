package com.hmall.item.index;

import com.hmall.api.dto.ItemIndexQueue;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class ItemIndexPublisher {
    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;

    @Bean
    public Queue itemIndexQueue() {
        return new Queue(ItemIndexQueue.NAME, true);
    }

    @Scheduled(fixedDelayString = "${hm.search.publish-delay-ms:1000}")
    public void publishPending() throws Exception {
        // AT 一阶段本地提交后仍可能回滚；等待二阶段清理同库 undo_log 后再发。
        List<long[]> rows = jdbc.query("SELECT item_id, revision FROM item_index_outbox s "
                + "WHERE pending = 1 AND NOT EXISTS (SELECT 1 FROM undo_log u WHERE u.xid = s.global_xid) "
                + "ORDER BY item_id LIMIT 100",
                (rs, row) -> new long[]{rs.getLong(1), rs.getLong(2)});
        for (long[] row : rows) {
            CorrelationData confirmation = new CorrelationData();
            rabbit.convertAndSend("", ItemIndexQueue.NAME, Long.toString(row[0]), message -> {
                message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                return message;
            }, confirmation);
            if (!confirmation.getFuture().get(5, TimeUnit.SECONDS).isAck() || confirmation.getReturned() != null) {
                log.warn("未确认商品索引消息，保留待发送记录 itemId={}", row[0]);
                return;
            }
            // 确认期间可能产生新修订，只清除本次已确认的版本。
            jdbc.update("UPDATE item_index_outbox SET pending=0 WHERE item_id=? AND revision=?", row[0], row[1]);
        }
    }
}
