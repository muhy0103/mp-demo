package com.hmall.cart.service;

import com.hmall.cart.domain.vo.CartVO;
import com.hmall.cart.service.impl.CartServiceImpl;
import org.junit.jupiter.api.Test;
import com.hmall.api.client.ItemClient;
import com.hmall.api.dto.ItemDTO;
import org.springframework.test.util.ReflectionTestUtils;
import static org.mockito.Mockito.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CartRemoteCallTest {
    private final ItemClient items = mock(ItemClient.class);
    private final CartServiceImpl service = new CartServiceImpl(items, mock(org.springframework.jdbc.core.JdbcTemplate.class));
    private final CartVO cart = new CartVO();

    private void load() {
        cart.setItemId(1L);
        ReflectionTestUtils.invokeMethod(service, "handleCartItems", List.of(cart));
    }

    @Test void fillsCurrentItemDetails() {
        ItemDTO item = new ItemDTO();
        item.setId(1L);
        item.setPrice(100);
        item.setStatus(1);
        item.setStock(5);
        when(items.queryItemByIds(anyCollection())).thenReturn(List.of(item));
        load();
        assertEquals(100, cart.getNewPrice());
        assertEquals(5, cart.getStock());
        assertEquals(1, cart.getStatus());
    }

    @Test void retainsSnapshotWhenItemServiceFails() {
        when(items.queryItemByIds(anyCollection())).thenThrow(new RuntimeException("offline"));
        load();
        assertNull(cart.getNewPrice());
        assertNull(cart.getStock());
    }

    @Test void retainsSnapshotWhenItemWasDeleted() {
        when(items.queryItemByIds(anyCollection())).thenReturn(List.of());
        load();
        assertNull(cart.getStatus());
    }
}
