package com.hmall.cart.config;

import org.springframework.amqp.rabbit.retry.ImmediateRequeueMessageRecoverer;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CartMessageConfig {
    @Bean
    public MessageRecoverer retryCartCleanup() {
        return new ImmediateRequeueMessageRecoverer();
    }
}
