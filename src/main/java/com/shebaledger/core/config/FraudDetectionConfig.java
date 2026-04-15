package com.shebaledger.fraud_detection.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;

/**
 * FraudDetectionConfig
 * UPDATED: Merged heuristic constants with Infrastructure requirements.
 * Enables Feign Clients and provides JSONB serialization support.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "sheba.fraud-detection")
@EnableFeignClients(basePackages = "com.shebaledger.fraud_detection.client")
public class FraudDetectionConfig {

    // --- HEURISTIC THRESHOLDS (From your YAML) ---
    
    private int velocityLimit = 10;
    private int batchSizeLimit = 100;
    private BigDecimal roundThreshold = new BigDecimal("0.85");
    private double benfordDeviationLimit = 0.15;
    private double autoSuspensionThreshold = 0.85;
    private boolean enableNationalIdStepUp = true;
    private int maxSharedDevices = 2;

    // --- INFRASTRUCTURE BEANS ---

    /**
     * Fixes JSONB Serialization.
     * Registers JavaTimeModule so LocalDateTime fields in your entities 
     * don't crash the Jackson serializer when saving to PostgreSQL.
     */
    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }
}
