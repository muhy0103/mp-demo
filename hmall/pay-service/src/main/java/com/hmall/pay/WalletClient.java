package com.hmall.pay;

import lombok.Value;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "user-service")
public interface WalletClient {
    @PostMapping("/internal/users/debit")
    void debit(@RequestBody Debit debit);

    @Value
    class Debit {
        long payId;
        int amount;
        String password;

        @Override
        public String toString() {
            return "Debit(payId=" + payId + ", amount=" + amount + ")";
        }
    }
}
