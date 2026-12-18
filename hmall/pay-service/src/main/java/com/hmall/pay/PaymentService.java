package com.hmall.pay;

import com.hmall.common.exception.BadRequestException;
import com.hmall.common.utils.UserContext;
import io.seata.spring.annotation.GlobalTransactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PaymentService {
    static final int PENDING = 1, SUCCESS = 2;
    private static final String VIEW = "select id,order_id as bizOrderNo,amount,status,pay_time as paySuccessTime from pay_order ";
    private final JdbcTemplate db;
    private final OrderClient orders;
    private final WalletClient wallet;

    @Transactional
    public long apply(long orderId) {
        long userId = UserContext.requireUser();
        OrderClient.Order order = orders.get(orderId);
        if (order == null || order.userId != userId || order.id != orderId || order.totalFee <= 0) {
            throw new BadRequestException("无效的业务订单");
        }
        List<Long> existing = db.queryForList("select id from pay_order where order_id=? and user_id=?",
                Long.class, orderId, userId);
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        if (order.status != PENDING) {
            throw new BadRequestException("订单当前状态不能支付");
        }
        try {
            db.update("insert into pay_order(order_id,user_id,amount,status,event_pending) values(?,?,?,?,?)",
                    orderId, userId, order.totalFee, PENDING, false);
        } catch (DuplicateKeyException sameOrder) {
            // Another request has created the unique payment. The locking read sees its committed row.
        }
        return db.queryForObject("select id from pay_order where order_id=? and user_id=? for update", Long.class, orderId, userId);
    }

    @GlobalTransactional(name = "balance-payment", rollbackFor = Exception.class)
    @Transactional
    public void pay(long id, String password) {
        long userId = UserContext.requireUser();
        List<Map<String, Object>> rows = db.queryForList("select order_id,amount,status from pay_order "
                + "where id=? and user_id=? for update", id, userId);
        if (rows.isEmpty()) {
            throw new BadRequestException("支付单不存在");
        }
        Map<String, Object> pay = rows.get(0);
        if (((Number) pay.get("status")).intValue() == SUCCESS) {
            return;
        }
        long orderId = ((Number) pay.get("order_id")).longValue();
        int amount = ((Number) pay.get("amount")).intValue();
        if (orders.claim(orderId) != amount) {
            throw new BadRequestException("支付金额与订单不符");
        }
        wallet.debit(new WalletClient.Debit(id, amount, password));
        db.update("update pay_order set status=?,pay_time=current_timestamp(6),event_pending=true where id=?", SUCCESS, id);
    }

    public List<Map<String, Object>> list() {
        return db.queryForList(VIEW + "where user_id=? order by id desc limit 100", UserContext.requireUser());
    }

    public Map<String, Object> find(long orderId) {
        List<Map<String, Object>> rows = db.queryForList(VIEW + "where order_id=? and user_id=?", orderId, UserContext.requireUser());
        if (rows.isEmpty()) {
            throw new BadRequestException("支付单不存在");
        }
        return rows.get(0);
    }
}
