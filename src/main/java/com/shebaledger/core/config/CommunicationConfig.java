package com.shebaledger.core.config;

import com.africastalking.AfricasTalking;
import com.africastalking.SmsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class CommunicationConfig {

    @Value("${africas-talking.api-key}")
    private String apiKey;

    @Value("${africas-talking.username}")
    private String username;

    @Value("${africas-talking.host-override:api.sandbox.africastalking.com}")
    private String hostOverride;

    @Bean
    public SmsService smsService() {
        try {
            if (hostOverride != null && !hostOverride.isBlank()) {
                AfricasTalking.hostOverride = normalizeHostOverride(hostOverride);
            }
            AfricasTalking.initialize(username, apiKey);
            log.info("Africa's Talking SMS service initialized successfully");
            return AfricasTalking.getService(SmsService.class);
        } catch (Exception e) {
            log.error("Failed to initialize Africa's Talking SMS service", e);
            throw new RuntimeException("SMS service initialization failed", e);
        }
    }

    private static String normalizeHostOverride(String value) {
        String trimmed = value.trim();
        try {
            java.net.URI uri = java.net.URI.create(trimmed);
            if (uri.getHost() != null) {
                return uri.getPort() > 0 ? uri.getHost() + ":" + uri.getPort() : uri.getHost();
            }
        } catch (IllegalArgumentException ignored) {
        }
        return trimmed.replaceFirst("^https?://", "").replaceFirst("/+$", "").replaceFirst("/.*$", "");
    }
}