package com.hmall.pay;

import com.hmall.common.exception.CommonException;
import com.hmall.common.utils.UserContext;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {
    private PaymentService payments;
    private OrderClient orders;
    private WalletClient wallet;

    @BeforeEach void setUp() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:pay" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        JdbcTemplate db = new JdbcTemplate(source);
        db.execute("create table pay_order(id bigint auto_increment primary key, order_id bigint unique,user_id bigint,amount int,status int,event_pending boolean,pay_time timestamp)");
        db.update("insert into pay_order values(7,13,1,99,1,false,null)");
        orders = mock(OrderClient.class);
        wallet = mock(WalletClient.class);
        payments = new PaymentService(db, orders, wallet);
        when(orders.claim(13)).thenReturn(99);
        UserContext.setUser(1L);
    }

    @AfterEach void tearDown() { UserContext.removeUser(); }

    @Test void applyingTwiceReusesThePaymentAndUsesTheOrderAmount() {
        OrderClient.Order order = new OrderClient.Order();
        order.id = 14;
        order.userId = 1;
        order.totalFee = 125;
        order.status = 1;
        when(orders.get(14)).thenReturn(order);
        long id = payments.apply(14);
        assertEquals(id, payments.apply(14));
        assertEquals(125, payments.find(14).get("amount"));
    }

    @Test void duplicateSubmissionDebitsOnlyOnce() {
        payments.pay(7, "123456");
        payments.pay(7, "123456");
        verify(orders, times(1)).claim(13);
        verify(wallet, times(1)).debit(new WalletClient.Debit(7,99,"123456"));
    }

    @Test void ownershipAndServerAmountAreCheckedBeforeDebit() {
        UserContext.setUser(2L);
        assertThrows(CommonException.class, () -> payments.pay(7, "123456"));
        verifyNoInteractions(orders, wallet);
        UserContext.setUser(1L);
        when(orders.claim(13)).thenReturn(100);
        assertThrows(CommonException.class, () -> payments.pay(7, "123456"));
        verifyNoInteractions(wallet);
    }
}
