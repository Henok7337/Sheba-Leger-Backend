package com.shebaledger.core.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j configuration for distributed circuit breaker backed by Redis.
 * Provides fault tolerance for external service calls like Chapa payment gateway.
 */
@Configuration
public class ResilienceConfig {

    @Bean
    public CircuitBreaker chapaCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(50.0f) // Open circuit if 50% of calls fail
                .waitDurationInOpenState(Duration.ofSeconds(60)) // Stay open for 60 seconds
                .slidingWindowSize(10) // Consider last 10 calls
                .minimumNumberOfCalls(5) // Need at least 5 calls before opening
                .permittedNumberOfCallsInHalfOpenState(3) // Allow 3 test calls when half-open
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .build();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(config);
        return registry.circuitBreaker("chapa");
    }
}