package com.hmall.item.controller;

import com.hmall.item.domain.po.Item;
import com.hmall.item.index.ItemIndexOutbox;
import com.hmall.item.service.IItemService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ItemFormTest {
    @Test
    void bindsAdminFieldsAndPublishesGeneratedId() throws Exception {
        IItemService items = mock(IItemService.class);
        ItemIndexOutbox outbox = mock(ItemIndexOutbox.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ItemController(items, outbox)).build();
        when(items.save(any(Item.class))).thenAnswer(invocation -> {
            invocation.<Item>getArgument(0).setId(42L);
            return true;
        });
        mvc.perform(post("/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"手机\",\"brand\":\"小米\",\"category\":\"数码\",\"price\":199900,"
                        + "\"stock\":12,\"image\":\"/phone.jpg\",\"spec\":\"白色\",\"isAD\":true,\"status\":2}"))
                .andExpect(status().isOk());
        ArgumentCaptor<Item> created = ArgumentCaptor.forClass(Item.class);
        verify(items).save(created.capture());
        Item item = created.getValue();
        assertEquals("手机", item.getName());
        assertEquals("小米", item.getBrand());
        assertEquals("数码", item.getCategory());
        assertEquals(199900, item.getPrice());
        assertEquals(12, item.getStock());
        assertEquals("/phone.jpg", item.getImage());
        assertEquals("白色", item.getSpec());
        assertTrue(item.getIsAD());
        assertEquals(2, item.getStatus());
        verify(outbox).record(42L);

        when(items.updateById(any(Item.class))).thenReturn(true);
        mvc.perform(put("/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":42,\"price\":179900,\"isAD\":false,\"status\":1}"))
                .andExpect(status().isOk());
        ArgumentCaptor<Item> edited = ArgumentCaptor.forClass(Item.class);
        verify(items).updateById(edited.capture());
        assertFalse(edited.getValue().getIsAD());
        assertEquals(179900, edited.getValue().getPrice());
        assertNull(edited.getValue().getStatus());
        verify(outbox, times(2)).record(42L);
    }
}
