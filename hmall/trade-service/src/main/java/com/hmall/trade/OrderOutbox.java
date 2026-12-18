package com.hmall.trade;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.seata.spring.annotation.GlobalLock;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class OrderOutbox {
    private final JdbcTemplate db;
    private final RabbitTemplate rabbit;
    private final ObjectMapper json;

    // Seata's locking read waits for the producing global transaction to finish.
    // A crash after a broker confirm can redeliver, so consumers deduplicate.
    @GlobalLock
    @Transactional(rollbackFor = Exception.class)
    public void publish(long id) throws Exception {
        List<Map<String, Object>> rows = db.queryForList("select routing_key,payload from trade_outbox where id=? for update", id);
        if (rows.isEmpty()) {
            return;
        }
        String routingKey = (String) rows.get(0).get("routing_key");
        String payload = (String) rows.get(0).get("payload");
        Message message = MessageBuilder.withBody(payload.getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json").setDeliveryMode(MessageDeliveryMode.PERSISTENT).build();
        if ("order.delay".equals(routingKey)) {
            long expiresAt = json.readTree(payload).path("expiresAt").asLong();
            message.getMessageProperties().setExpiration(Long.toString(Math.max(0L, expiresAt - System.currentTimeMillis())));
        }
        CorrelationData receipt = new CorrelationData();
        rabbit.send("trade.direct", routingKey, message, receipt);
        CorrelationData.Confirm confirm = receipt.getFuture().get(5, TimeUnit.SECONDS);
        if (!confirm.isAck() || receipt.getReturned() != null) {
            throw new IllegalStateException("RabbitMQ 未接收事件 " + routingKey + ", id=" + id);
        }
        db.update("delete from trade_outbox where id=?", id);
    }
}
