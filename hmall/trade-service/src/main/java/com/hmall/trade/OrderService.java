package com.hmall.trade;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hmall.api.client.ItemClient;
import com.hmall.api.dto.ItemDTO;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.utils.UserContext;
import io.seata.spring.annotation.GlobalLock;
import io.seata.spring.annotation.GlobalTransactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {
    static final int PENDING = 1, PAID = 2, CANCELLED = 5, PAYMENT_CLAIMED = 6;
    private final JdbcTemplate db;
    private final ItemClient items;
    private final StockClient stock;
    private final AddressClient addresses;
    private final ObjectMapper json;
    private final Duration timeout;

    public OrderService(JdbcTemplate db, ItemClient items, StockClient stock, AddressClient addresses,
                        ObjectMapper json, @Value("${hm.order-timeout-ms}") long timeoutMs) {
        this.db = db;
        this.items = items;
        this.stock = stock;
        this.addresses = addresses;
        this.json = json;
        this.timeout = Duration.ofMillis(timeoutMs);
    }

    @GlobalTransactional(name = "create-order", rollbackFor = Exception.class)
    @Transactional
    public long create(OrderController.OrderForm form) {
        long userId = UserContext.requireUser();
        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderController.Line line : form.details) {
            if (quantities.putIfAbsent(line.itemId, line.num) != null) {
                throw new BadRequestException("订单中有重复商品");
            }
        }
        Map<String, Object> address = addresses.get(form.addressId);
        if (address == null || address.isEmpty()) {
            throw new BadRequestException("无效的收货地址");
        }
        Map<Long, ItemDTO> snapshot = new HashMap<>();
        for (ItemDTO item : items.queryItemByIds(quantities.keySet())) {
            snapshot.put(item.getId(), item);
        }
        long total = 0;
        for (Map.Entry<Long, Integer> line : quantities.entrySet()) {
            ItemDTO item = snapshot.get(line.getKey());
            if (item == null || !Integer.valueOf(1).equals(item.getStatus()) || item.getPrice() == null || item.getPrice() <= 0) {
                throw new BadRequestException("商品已下架或价格无效");
            }
            total += (long) item.getPrice() * line.getValue();
            if (total > Integer.MAX_VALUE) {
                throw new BadRequestException("订单金额超出范围");
            }
        }
        LocalDateTime now = db.queryForObject("select current_timestamp(6)", Timestamp.class).toLocalDateTime();
        long id = insertOrder(userId, form, (int) total, encode(address), now);
        Map<Long, Integer> deltas = new TreeMap<>();
        for (Map.Entry<Long, Integer> line : quantities.entrySet()) {
            ItemDTO item = snapshot.get(line.getKey());
            db.update("insert into order_detail(order_id,item_id,num,price,name,image,spec) values(?,?,?,?,?,?,?)",
                    id, item.getId(), line.getValue(), item.getPrice(), item.getName(), item.getImage(), item.getSpec());
            deltas.put(item.getId(), -line.getValue());
        }
        stock.adjust(deltas);
        enqueue("order.created", Map.of("orderId", id, "userId", userId, "itemIds", quantities.keySet(),
                "createTime", now.toString()));
        enqueue("order.delay", Map.of("orderId", id, "expiresAt", System.currentTimeMillis() + timeout.toMillis()));
        return id;
    }

    private long insertOrder(long userId, OrderController.OrderForm form, int total, String address, LocalDateTime now) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        db.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "insert into trade_order(user_id,address_id,address_snapshot,total_fee,payment_type,status,create_time,expire_time) "
                            + "values(?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS);
            statement.setLong(1, userId);
            statement.setLong(2, form.addressId);
            statement.setString(3, address);
            statement.setInt(4, total);
            statement.setInt(5, form.paymentType);
            statement.setInt(6, PENDING);
            statement.setTimestamp(7, Timestamp.valueOf(now));
            statement.setTimestamp(8, Timestamp.valueOf(now.plus(timeout)));
            return statement;
        }, keys);
        return Objects.requireNonNull(keys.getKey()).longValue();
    }

    private void enqueue(String key, Object body) {
        db.update("insert into trade_outbox(routing_key,payload) values(?,?)", key, encode(body));
    }

    private String encode(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("无法序列化订单数据", e);
        }
    }

    @GlobalLock
    @Transactional
    public Map<String, Object> get(long id) {
        List<Map<String, Object>> rows = db.query("select id,user_id,total_fee,payment_type,status,create_time,expire_time,pay_time "
                + "from trade_order where id=? and user_id=? for update", (rs, index) -> {
            Map<String, Object> order = new LinkedHashMap<>();
            order.put("id", rs.getLong("id"));
            order.put("userId", rs.getLong("user_id"));
            order.put("totalFee", rs.getInt("total_fee"));
            order.put("paymentType", rs.getInt("payment_type"));
            order.put("status", rs.getInt("status"));
            order.put("createTime", rs.getTimestamp("create_time").toLocalDateTime());
            order.put("expireTime", rs.getTimestamp("expire_time").toLocalDateTime());
            Timestamp paid = rs.getTimestamp("pay_time");
            if (paid != null) {
                order.put("payTime", paid.toLocalDateTime());
            }
            return order;
        }, id, UserContext.requireUser());
        if (rows.isEmpty()) {
            throw new BadRequestException("订单不存在");
        }
        Map<String, Object> order = rows.get(0);
        order.put("details", db.queryForList("select item_id as itemId,num,price,name,image,spec "
                + "from order_detail where order_id=? order by id", id));
        return order;
    }

    // Reserve the transition inside the same Seata transaction as the wallet debit.
    @Transactional
    public int claimPayment(long id) {
        long userId = UserContext.requireUser();
        int claimed = db.update("update trade_order set status=? where id=? and user_id=? and status=? "
                + "and expire_time>current_timestamp(6)", PAYMENT_CLAIMED, id, userId, PENDING);
        if (claimed != 1) {
            throw new BadRequestException("订单已过期、已支付或不属于当前用户");
        }
        return db.queryForObject("select total_fee from trade_order where id=?", Integer.class, id);
    }

    @GlobalTransactional(name = "expire-order", rollbackFor = Exception.class)
    @Transactional
    public void cancelIfExpired(long id) {
        if (db.update("update trade_order set status=? where id=? and status=? and expire_time<=current_timestamp(6)",
                CANCELLED, id, PENDING) != 1) {
            return;
        }
        Map<Long, Integer> restore = new TreeMap<>();
        db.query("select item_id,num from order_detail where order_id=?", rs -> {
            restore.put(rs.getLong("item_id"), rs.getInt("num"));
        }, id);
        stock.adjust(restore);
    }

    @GlobalLock
    @Transactional
    public void markPaid(long id) {
        db.update("update trade_order set status=?,payment_type=3,pay_time=current_timestamp(6) where id=? and status=?",
                PAID, id, PAYMENT_CLAIMED);
    }
}
