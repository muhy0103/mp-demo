package com.hmall.trade;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hmall.api.client.ItemClient;
import com.hmall.api.dto.ItemDTO;
import com.hmall.common.exception.CommonException;
import com.hmall.common.utils.UserContext;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.Map;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrderServiceTest {
    private JdbcTemplate db;
    private OrderService orders;
    private StockClient stock;
    private ItemClient items;
    private AddressClient addresses;

    @BeforeEach void setUp() {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:trade" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        db = new JdbcTemplate(source);
        db.execute("create table trade_order(id bigint auto_increment primary key,user_id bigint,total_fee int,status int,expire_time timestamp,payment_type int,pay_time timestamp,address_id bigint,address_snapshot varchar(2000),create_time timestamp)");
        db.execute("create table order_detail(id bigint auto_increment primary key,order_id bigint,item_id bigint,num int,price int,name varchar(100),image varchar(200),spec varchar(200))");
        db.execute("create table trade_outbox(id bigint auto_increment primary key,routing_key varchar(60),payload varchar(2000))");
        db.update("insert into trade_order(id,user_id,total_fee,status,expire_time,payment_type) values(1,1,99,1,dateadd('hour',1,current_timestamp),3)");
        db.update("insert into order_detail(id,order_id,item_id,num) values(1,1,12,3)");
        stock = mock(StockClient.class);
        items = mock(ItemClient.class);
        addresses = mock(AddressClient.class);
        orders = new OrderService(db, items, stock, addresses, new ObjectMapper(), 1800000);
        UserContext.setUser(1L);
    }

    @AfterEach void tearDown() { UserContext.removeUser(); }

    @Test void checkoutSnapshotsCatalogPricesAndEnqueuesCartAndExpiry() {
        ItemDTO item = new ItemDTO();
        item.setId(9L);
        item.setName("手机");
        item.setPrice(111);
        item.setStatus(1);
        when(items.queryItemByIds(anyCollection())).thenReturn(List.of(item));
        when(addresses.get(61)).thenReturn(Map.of("contact", "Jack"));
        OrderController.OrderForm form = new OrderController.OrderForm();
        OrderController.Line line = new OrderController.Line();
        line.itemId = 9;
        line.num = 3;
        form.details = List.of(line);
        form.addressId = 61;
        form.paymentType = 3;
        long id = orders.create(form);
        assertEquals(333, orders.get(id).get("totalFee"));
        verify(stock).adjust(Map.of(9L,-3));
        assertEquals(List.of("order.created","order.delay"),
                db.queryForList("select routing_key from trade_outbox order by id", String.class));
    }

    @Test void paymentClaimPreventsStockRestoration() {
        UserContext.setUser(2L);
        assertThrows(CommonException.class, () -> orders.claimPayment(1));
        UserContext.setUser(1L);
        assertEquals(99, orders.claimPayment(1));
        db.update("update trade_order set expire_time=current_timestamp");
        orders.cancelIfExpired(1);
        orders.markPaid(1);
        orders.markPaid(1);
        verifyNoInteractions(stock);
        assertEquals(2, db.queryForObject("select status from trade_order where id=1", Integer.class));
    }

    @Test void timeoutRestocksOnlyOnceAndRejectsLatePayment() {
        db.update("update trade_order set expire_time=current_timestamp");
        orders.cancelIfExpired(1);
        orders.cancelIfExpired(1);
        assertThrows(CommonException.class, () -> orders.claimPayment(1));
        verify(stock, times(1)).adjust(Map.of(12L,3));
    }
}
