package com.hmall.trade;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.retry.ImmediateRequeueMessageRecoverer;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.io.IOException;

@Configuration
@RequiredArgsConstructor
public class OrderMessaging {
    private final OrderService orders;
    private final ObjectMapper json;

    @Bean
    public MessageRecoverer requeueAfterRetry() {
        return new ImmediateRequeueMessageRecoverer();
    }

    @Bean
    public Declarables orderTopology() {
        DirectExchange exchange = new DirectExchange("trade.direct");
        Queue cart = QueueBuilder.durable("cart.order.created").build();
        Queue paid = QueueBuilder.durable("trade.pay.success").build();
        Queue timeout = QueueBuilder.durable("trade.order.timeout").build();
        Queue delay = QueueBuilder.durable("trade.order.delay.per-message")
                .deadLetterExchange(exchange.getName()).deadLetterRoutingKey("order.timeout").build();
        return new Declarables(exchange, cart, paid, timeout, delay,
                BindingBuilder.bind(cart).to(exchange).with("order.created"),
                BindingBuilder.bind(paid).to(exchange).with("pay.success"),
                BindingBuilder.bind(delay).to(exchange).with("order.delay"),
                BindingBuilder.bind(timeout).to(exchange).with("order.timeout"));
    }

    @RabbitListener(queues = "trade.pay.success")
    public void onPaid(Message message) {
        orders.markPaid(orderId(message));
    }

    @RabbitListener(queues = "trade.order.timeout")
    public void onTimeout(Message message) {
        orders.cancelIfExpired(orderId(message));
    }

    private long orderId(Message message) {
        try {
            JsonNode body = json.readTree(message.getBody());
            if (body != null && body.path("orderId").canConvertToLong() && body.path("orderId").longValue() > 0) {
                return body.get("orderId").longValue();
            }
        } catch (IOException e) {
            throw new AmqpRejectAndDontRequeueException("订单消息不是 JSON", e);
        }
        throw new AmqpRejectAndDontRequeueException("订单消息缺少有效的 orderId");
    }
}
