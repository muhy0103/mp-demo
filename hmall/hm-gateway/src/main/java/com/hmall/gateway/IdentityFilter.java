package com.hmall.gateway;

import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.JWTSignerUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Component
public class IdentityFilter implements GlobalFilter, Ordered {
    private final byte[] signingKey;

    public IdentityFilter(@Value("${HM_JWT_SECRET}") String secret) {
        this.signingKey = secret.getBytes(StandardCharsets.UTF_8);
    }

    public int getOrder() {
        return -100;
    }

    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getRawPath();
        String method = request.getMethodValue();
        boolean read = "GET".equals(method);
        boolean publicPath = ("POST".equals(method) && "/users/login".equals(path))
                || (read && (path.matches("/items/\\d+") || "/items".equals(path)))
                || ((read || "POST".equals(method)) && path.matches("/search/(list|suggestion|filters)"));
        // Privileged service-to-service routes never pass the browser gateway.
        if (!(publicPath || path.matches("/(carts|orders|pay-orders|addresses)(/\\d+)?")
                || path.matches("/(order|pay)/status/\\d+") || path.matches("/items(/page|/\\d+|/status/\\d+/[12])?"))) {
            return reject(exchange, HttpStatus.NOT_FOUND, "接口不存在");
        }
        String token = request.getHeaders().getFirst("Authorization");
        ServerHttpRequest.Builder downstream = request.mutate().headers(h -> {
            h.remove("user-info");
            h.remove("TX_XID");
            h.remove("Authorization");
        });
        if (token == null || token.isBlank()) {
            if (!publicPath) return reject(exchange, HttpStatus.UNAUTHORIZED, "请先登录");
        } else {
            try {
                if (token.startsWith("Bearer ")) token = token.substring(7);
                JWT jwt = JWT.of(token).setSigner(JWTSignerUtil.hs256(signingKey));
                long expiration = Long.parseLong(String.valueOf(jwt.getPayload("exp")));
                long userId = Long.parseLong(String.valueOf(jwt.getPayload("sub")));
                if (!"HS256".equals(jwt.getHeader("alg")) || !jwt.verify() || userId <= 0
                        || expiration <= Instant.now().getEpochSecond()) {
                    return reject(exchange, HttpStatus.UNAUTHORIZED, "登录已失效");
                }
                if (path.startsWith("/items") && !publicPath && !"admin".equals(jwt.getPayload("role"))) {
                    return reject(exchange, HttpStatus.FORBIDDEN, "需要管理员权限");
                }
                downstream.header("user-info", String.valueOf(userId));
            } catch (RuntimeException invalidToken) {
                return reject(exchange, HttpStatus.UNAUTHORIZED, "登录已失效");
            }
        }
        return chain.filter(exchange.mutate().request(downstream.build()).build());
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"code\":" + status.value() + ",\"msg\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return exchange.getResponse().writeWith(Mono.just(exchange.getResponse().bufferFactory().wrap(body)));
    }
}
