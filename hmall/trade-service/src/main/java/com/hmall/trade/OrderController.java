package com.hmall.trade;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import javax.validation.constraints.*;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orders;

    @PostMapping("/orders")
    public long create(@Valid @RequestBody OrderForm form) {
        return orders.create(form);
    }

    @GetMapping("/orders/{id}")
    public Map<String, Object> get(@PathVariable long id) {
        return orders.get(id);
    }

    @PostMapping("/internal/orders/{id}/claim-payment")
    public int claimPayment(@PathVariable long id) {
        return orders.claimPayment(id);
    }

    public static class OrderForm {
        @Positive public long addressId;
        @Min(1) @Max(3) public int paymentType;
        @NotEmpty @Size(max = 100) public List<@NotNull @Valid Line> details;
    }

    public static class Line {
        @Positive public long itemId;
        @Positive public int num;
    }
}
