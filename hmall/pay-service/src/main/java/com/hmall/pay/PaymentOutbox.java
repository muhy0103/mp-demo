package com.hmall.pay;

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
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class PaymentOutbox {
    private final JdbcTemplate db;
    private final RabbitTemplate rabbit;

    // Seata's locking read waits for the producing global transaction to finish.
    // A crash after a broker confirm can redeliver, so consumers deduplicate.
    @GlobalLock
    @Transactional(rollbackFor = Exception.class)
    public void publish(long id) throws Exception {
        List<Long> orderIds = db.queryForList("select order_id from pay_order where id=? and event_pending=true for update",
                Long.class, id);
        if (orderIds.isEmpty()) {
            return;
        }
        String routingKey = "pay.success";
        String payload = "{\"orderId\":" + orderIds.get(0) + "}";
        Message message = MessageBuilder.withBody(payload.getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json").setDeliveryMode(MessageDeliveryMode.PERSISTENT).build();
        CorrelationData receipt = new CorrelationData();
        rabbit.send("trade.direct", routingKey, message, receipt);
        CorrelationData.Confirm confirm = receipt.getFuture().get(5, TimeUnit.SECONDS);
        if (!confirm.isAck() || receipt.getReturned() != null) {
            throw new IllegalStateException("RabbitMQ 未接收事件 " + routingKey + ", id=" + id);
        }
        db.update("update pay_order set event_pending=false where id=?", id);
    }
}
