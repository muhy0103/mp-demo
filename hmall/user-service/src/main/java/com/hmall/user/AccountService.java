package com.hmall.user;

import cn.hutool.crypto.digest.BCrypt;
import cn.hutool.jwt.JWT;
import com.hmall.common.exception.BadRequestException;
import com.hmall.common.exception.UnauthorizedException;
import com.hmall.common.utils.UserContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class AccountService {
    private final JdbcTemplate db;
    private final byte[] jwtKey;

    public AccountService(JdbcTemplate db, @Value("${hm.jwt-secret}") String secret) {
        this.db = db;
        this.jwtKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    public Map<String, Object> login(String username, String password) {
        List<Map<String, Object>> rows = db.queryForList(
                "select id,username,password_hash,role_name,balance from account where username=?", username);
        if (rows.isEmpty() || !BCrypt.checkpw(password, (String) rows.get(0).get("password_hash"))) {
            throw new UnauthorizedException("用户名或密码错误");
        }
        Map<String, Object> row = rows.get(0);
        long now = Instant.now().getEpochSecond();
        String token = JWT.create().setPayload("sub", row.get("id").toString())
                .setPayload("role", row.get("role_name")).setPayload("iat", now)
                .setPayload("exp", now + 7200).setKey(jwtKey).sign();
        return Map.of("token", token, "userId", row.get("id"), "username", row.get("username"),
                "role", row.get("role_name"), "balance", row.get("balance"));
    }

    public List<Map<String, Object>> addresses() {
        return db.queryForList("select id,user_id as userId,contact,mobile,province,city,town,street,"
                + "is_default as isDefault from address where user_id=? order by is_default desc,id", UserContext.requireUser());
    }

    public Map<String, Object> address(long id) {
        List<Map<String, Object>> rows = db.queryForList("select id,contact,mobile,province,city,town,street "
                + "from address where id=? and user_id=?", id, UserContext.requireUser());
        if (rows.isEmpty()) {
            throw new BadRequestException("收货地址不存在");
        }
        return rows.get(0);
    }

    @Transactional
    public void debit(long payId, int amount, String password) {
        long userId = UserContext.requireUser();
        if (amount <= 0 || payId <= 0) {
            throw new BadRequestException("无效的扣款请求");
        }
        List<String> hashes = db.queryForList("select pay_hash from account where id=? for update", String.class, userId);
        if (hashes.isEmpty() || !BCrypt.checkpw(password, hashes.get(0))) {
            throw new BadRequestException("支付密码错误");
        }
        List<Map<String, Object>> previous = db.queryForList("select user_id,amount from wallet_debit where pay_id=?", payId);
        if (!previous.isEmpty()) {
            Map<String, Object> debit = previous.get(0);
            if (((Number) debit.get("user_id")).longValue() != userId || ((Number) debit.get("amount")).intValue() != amount) {
                throw new BadRequestException("支付单与历史扣款不一致");
            }
            return;
        }
        if (db.update("update account set balance=balance-? where id=? and balance>=?", amount, userId, amount) != 1) {
            throw new BadRequestException("账户余额不足");
        }
        db.update("insert into wallet_debit(pay_id,user_id,amount) values(?,?,?)", payId, userId, amount);
    }
}
