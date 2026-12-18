package com.hmall.user;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import javax.validation.constraints.*;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class AccountController {
    private final AccountService accounts;

    @PostMapping("/users/login")
    public Map<String, Object> login(@Valid @RequestBody Login form) {
        return accounts.login(form.username, form.password);
    }

    @GetMapping("/addresses")
    public List<Map<String, Object>> addresses() {
        return accounts.addresses();
    }

    @GetMapping("/addresses/{id}")
    public Map<String, Object> address(@PathVariable long id) {
        return accounts.address(id);
    }

    @PostMapping("/internal/users/debit")
    public void debit(@Valid @RequestBody Debit form) {
        accounts.debit(form.payId, form.amount, form.password);
    }

    public static class Login {
        @NotBlank @Size(max = 64) public String username;
        @NotBlank @Size(max = 72) public String password;
    }

    public static class Debit {
        @Positive public long payId;
        @Positive public int amount;
        @NotBlank @Size(max = 72) public String password;
    }
}
