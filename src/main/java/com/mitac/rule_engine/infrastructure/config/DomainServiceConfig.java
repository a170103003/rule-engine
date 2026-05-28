package com.mitac.rule_engine.infrastructure.config;

import com.mitac.rule_engine.domain.service.InServiceDecisionDomainService;
import com.mitac.rule_engine.domain.service.OutServiceDecisionDomainService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Infrastructure configuration: exposes domain services as Spring beans.
 * Domain services themselves carry no Spring annotations to keep them pure.
 *
 * <p>The {@code AppCusresJdbcRepository} and {@code KafkaConsumerConfig} beans are registered
 * automatically via {@code @Repository} / {@code @Configuration} component scanning.
 */
@Configuration
public class DomainServiceConfig {

    @Bean
    public InServiceDecisionDomainService inServiceDecisionDomainService() {
        return new InServiceDecisionDomainService();
    }

    @Bean
    public OutServiceDecisionDomainService outServiceDecisionDomainService() {
        return new OutServiceDecisionDomainService();
    }
}
