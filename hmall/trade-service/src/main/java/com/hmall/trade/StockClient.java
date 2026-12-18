package com.hmall.trade;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import java.util.Map;

@FeignClient(name = "item-service", contextId = "tradeStockClient")
public interface StockClient {
    @PostMapping("/internal/items/stock")
    void adjust(@RequestBody Map<Long, Integer> deltas);
}
