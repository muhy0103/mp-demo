package com.hmall.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;
import static org.junit.jupiter.api.Assertions.*;

class IdentityFilterTest {
    private final IdentityFilter filter = new IdentityFilter("0123456789abcdef0123456789abcdef");

    @Test void guestCanSearchButIdentityIsAlwaysSetByGateway() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/search/list").header("user-info", "4"));
        filter.filter(exchange, next -> {
            assertNull(next.getRequest().getHeaders().getFirst("user-info"));
            return Mono.empty();
        }).block();
    }

    @Test void checkoutRequiresLogin() {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.post("/orders"));
        filter.filter(exchange, next -> Mono.error(new AssertionError())).block();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }
}
