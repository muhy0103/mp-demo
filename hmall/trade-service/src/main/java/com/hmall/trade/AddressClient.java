package com.hmall.trade;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.Map;

@FeignClient(name = "user-service", contextId = "tradeAddressClient")
public interface AddressClient {
    @GetMapping("/addresses/{id}")
    Map<String, Object> get(@PathVariable("id") long id);
}
