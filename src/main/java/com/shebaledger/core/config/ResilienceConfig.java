package com.shebaledger.core.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j configuration for distributed circuit breakers and retries.
 * Provides fault tolerance for payments (Chapa) and critical fraud operations (Identity, Meetings).
 */
@Configuration
public class ResilienceConfig {

    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final RetryRegistry retryRegistry;

    public ResilienceConfig() {
        // Initialize central registries with base defaults
        this.circuitBreakerRegistry = CircuitBreakerRegistry.ofDefaults();
        this.retryRegistry = RetryRegistry.ofDefaults();
    }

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

        return circuitBreakerRegistry.circuitBreaker("chapa", config);
    }

    /**
     * Circuit breaker to protect the Core Server from cascading slowdowns 
     * if the Identity Server experiencing downtime while processing user suspensions.
     */
    @Bean
    public CircuitBreaker identityServiceCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(40.0f) // Tight failure threshold for fast security isolation
                .slowCallRateThreshold(50.0f) // Trip breaker if 50% of calls are slow
                .slowCallDurationThreshold(Duration.ofSeconds(2)) // Calls taking > 2s are classified as slow
                .waitDurationInOpenState(Duration.ofSeconds(30)) 
                .slidingWindowSize(20)
                .minimumNumberOfCalls(10)
                .permittedNumberOfCallsInHalfOpenState(5)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .build();

        return circuitBreakerRegistry.circuitBreaker("identityService", config);
    }

    /**
     * Circuit breaker protecting the fraud monitoring pipeline against 
     * latency spikes from the Meeting Service component.
     */
    @Bean
    public CircuitBreaker meetingServiceCircuitBreaker() {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .permittedNumberOfCallsInHalfOpenState(2)
                .build();

        return circuitBreakerRegistry.circuitBreaker("meetingService", config);
    }

    /**
     * Safe retry policy for transient network hiccups during identity checks.
     */
    @Bean
    public Retry identityServiceRetry() {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(500)) // Short wait between retries to maintain low latency
                .retryExceptions(java.io.IOException.class, java.util.concurrent.TimeoutException.class)
                .build();

        return retryRegistry.retry("identityServiceRetry", config);
    }
}
