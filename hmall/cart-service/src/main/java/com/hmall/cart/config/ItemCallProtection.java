package com.hmall.cart.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRule;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeRuleManager;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.List;

@Component
public class ItemCallProtection {
    public static final String RESOURCE = "cart-query-items";
    private final Environment environment;

    public ItemCallProtection(Environment environment) {
        this.environment = environment;
    }

    @PostConstruct
    @EventListener(EnvironmentChangeEvent.class)
    public void reload() {
        FlowRule qps = new FlowRule(RESOURCE);
        qps.setGrade(RuleConstant.FLOW_GRADE_QPS);
        qps.setCount(environment.getProperty("hmall.cart.item-query-qps", Integer.class, 100));
        FlowRule concurrent = new FlowRule(RESOURCE);
        concurrent.setGrade(RuleConstant.FLOW_GRADE_THREAD);
        concurrent.setCount(environment.getProperty("hmall.cart.item-query-concurrency", Integer.class, 16));
        FlowRuleManager.loadRules(List.of(qps, concurrent));
        DegradeRule breaker = new DegradeRule(RESOURCE);
        breaker.setGrade(RuleConstant.DEGRADE_GRADE_EXCEPTION_RATIO);
        breaker.setCount(0.5);
        breaker.setMinRequestAmount(5);
        breaker.setStatIntervalMs(5000);
        breaker.setTimeWindow(10);
        DegradeRuleManager.loadRules(List.of(breaker));
    }
}
