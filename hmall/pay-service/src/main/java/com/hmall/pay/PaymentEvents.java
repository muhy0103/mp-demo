package com.hmall.pay;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class PaymentEvents {
    private final JdbcTemplate db;
    private final PaymentOutbox outbox;

    @Bean
    public Declarables paymentTopology() {
        DirectExchange exchange = new DirectExchange("trade.direct");
        Queue queue = QueueBuilder.durable("trade.pay.success").build();
        return new Declarables(exchange, queue, BindingBuilder.bind(queue).to(exchange).with("pay.success"));
    }

    @Scheduled(fixedDelayString = "${hm.event-poll-ms:1000}")
    public void publishPending() {
        for (long id : db.queryForList("select id from pay_order where event_pending=true order by id limit 50", Long.class)) {
            try {
                outbox.publish(id);
            } catch (Exception e) {
                log.warn("支付成功事件 {} 暂未投递，将重试", id, e);
                break;
            }
        }
    }
}
