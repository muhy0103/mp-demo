package com.hmall.common.config;

import com.hmall.common.utils.UserContext;
import com.hmall.common.exception.CommonException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.io.IOException;
import java.io.InputStream;

@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "feign.RequestInterceptor")
public class FeignIdentityConfig {
    @Bean
    public ErrorDecoder businessErrorDecoder(ObjectMapper json) {
        ErrorDecoder fallback = new ErrorDecoder.Default();
        return (method, response) -> {
            int status = response.status();
            if (status < 400 || status >= 500) {
                return fallback.decode(method, response);
            }
            if (response.body() != null) {
                try (InputStream body = response.body().asInputStream()) {
                    JsonNode error = json.readTree(body);
                    if (error != null && error.path("code").asInt() == status && error.path("msg").isTextual()) {
                        return new CommonException(error.get("msg").textValue(), status);
                    }
                } catch (IOException ignored) {
                    // Non-JSON errors from a proxy still retain the upstream HTTP status.
                }
            }
            return new CommonException("服务请求未通过校验", status);
        };
    }

    @Bean
    public RequestInterceptor userInfoForwarder() {
        return request -> {
            Long id = UserContext.getUser();
            if (id != null) {
                request.header("user-info", id.toString());
            }
        };
    }
}
