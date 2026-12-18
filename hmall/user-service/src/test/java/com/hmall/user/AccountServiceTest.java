package com.hmall.user;

import cn.hutool.jwt.JWT;
import cn.hutool.jwt.JWTUtil;
import com.hmall.common.exception.CommonException;
import com.hmall.common.utils.UserContext;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class AccountServiceTest {
    private static final String KEY = "unit-test-hmall-signing-key-of-adequate-length";
    private static final String HASH = "$2a$10$pIL966GY1NImkEIaRMG1Uu2AdOKC9l1c3KIedl7lFhbJfOf4H6eOm";
    private JdbcTemplate db;
    private AccountService accounts;

    @BeforeEach void setUp() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:user" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        db = new JdbcTemplate(source);
        db.execute("create table account(id bigint primary key, username varchar(32), password_hash varchar(100), pay_hash varchar(100), role_name varchar(16), balance int)");
        db.execute("create table wallet_debit(pay_id bigint primary key,user_id bigint,amount int)");
        db.update("insert into account values(1,'Jack',?,?,'user',100)", HASH, HASH);
        accounts = new AccountService(db, KEY);
        UserContext.setUser(1L);
    }

    @AfterEach void cleanUp() { UserContext.removeUser(); }

    @Test void loginSignsSubjectRoleAndExpiry() {
        String token = (String) accounts.login("Jack", "123456").get("token");
        JWT jwt = JWTUtil.parseToken(token).setKey(KEY.getBytes(StandardCharsets.UTF_8));
        assertTrue(jwt.verify());
        assertEquals("1", jwt.getPayload("sub"));
        assertEquals("user", jwt.getPayload("role"));
        assertTrue(((Number) jwt.getPayload("exp")).longValue() > System.currentTimeMillis() / 1000);
        assertThrows(CommonException.class, () -> accounts.login("Jack", "bad"));
    }

    @Test void aRepeatedDebitChangesTheBalanceOnce() {
        accounts.debit(20, 60, "123456");
        accounts.debit(20, 60, "123456");
        assertThrows(CommonException.class, () -> accounts.debit(21, 41, "123456"));
        assertThrows(CommonException.class, () -> accounts.debit(22, 1, "bad"));
        assertEquals(40, db.queryForObject("select balance from account", Integer.class));
    }
}
