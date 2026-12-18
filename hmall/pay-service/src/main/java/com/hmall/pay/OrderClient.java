package com.hmall.pay;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "trade-service")
public interface OrderClient {
    @GetMapping("/orders/{id}")
    Order get(@PathVariable("id") long id);

    @PostMapping("/internal/orders/{id}/claim-payment")
    int claim(@PathVariable("id") long id);

    class Order {
        public long id;
        public long userId;
        public int totalFee;
        public int status;
    }
}
