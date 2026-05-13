package com.shebaledger.core.config;

import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Hooks;

/**
 * ReactorSecurityContextConfig: Fixes the critical thread-safety bug in streaming endpoints.
 *
 * PROBLEM: When the /stream endpoint returns a Flux<String>, the LLM tool execution
 * happens on Reactor threads. SecurityContextHolder is thread-local, so getSecureMemberId()
 * returns null and crashes the application.
 *
 * SOLUTION: Enable Micrometer Context Propagation to pass SecurityContext to Reactor threads.
 * This ensures that SecurityContextHolder.getContext() works correctly in async tool calls.
 */
@Configuration
public class ReactorSecurityContextConfig {

    @PostConstruct
    public void init() {
        // Enable automatic propagation of ThreadLocals (like SecurityContext) across async boundaries
        Hooks.enableAutomaticContextPropagation();
    }
}