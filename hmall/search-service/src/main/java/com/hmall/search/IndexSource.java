package com.hmall.search;

import com.hmall.api.dto.ItemIndexSnapshot;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "item-service", contextId = "itemIndexSource")
public interface IndexSource {
    @GetMapping("/internal/items/index/{id}")
    ItemIndexSnapshot one(@PathVariable("id") long id);

    @GetMapping("/internal/items/index")
    List<ItemIndexSnapshot> scan(@RequestParam("after") long after, @RequestParam("limit") int limit);
}
