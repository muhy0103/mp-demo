package com.hmall.pay;

import com.hmall.common.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import javax.validation.constraints.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/pay-orders")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService payments;

    @PostMapping
    public String apply(@Valid @RequestBody Application form) {
        if (!"balance".equals(form.payChannelCode)) {
            throw new BadRequestException("课程环境支持余额支付");
        }
        return Long.toString(payments.apply(form.bizOrderNo));
    }

    @PostMapping("/{id}")
    public void pay(@PathVariable long id, @Valid @RequestBody Password form) {
        payments.pay(id, form.pw);
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return payments.list();
    }

    @GetMapping("/biz/{id}")
    public Map<String, Object> find(@PathVariable long id) {
        return payments.find(id);
    }

    public static class Application {
        @Positive public long bizOrderNo;
        @NotBlank public String payChannelCode;
    }

    public static class Password {
        @NotBlank @Size(max = 72) public String pw;
    }
}
