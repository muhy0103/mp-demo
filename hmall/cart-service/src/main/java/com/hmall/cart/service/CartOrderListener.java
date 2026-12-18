package com.hmall.cart.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class CartOrderListener {
    private final ObjectMapper json;
    private final JdbcTemplate jdbc;

    @Transactional
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "cart.order.created", durable = "true"),
            exchange = @Exchange(name = "trade.direct", type = "direct"), key = "order.created"))
    public void clearPurchasedItems(Message message) throws IOException {
        JsonNode event = json.readTree(message.getBody());
        long orderId = event.required("orderId").longValue();
        if (jdbc.update("INSERT IGNORE INTO cart_processed_order(order_id) VALUES (?)", orderId) == 0) return;
        long userId = event.required("userId").longValue();
        LocalDateTime placed = LocalDateTime.parse(event.required("createTime").asText());
        for (JsonNode item : event.required("itemIds")) {
            jdbc.update("DELETE FROM cart WHERE user_id=? AND item_id=? AND update_time <= ?", userId, item.longValue(), placed);
        }
    }
}
