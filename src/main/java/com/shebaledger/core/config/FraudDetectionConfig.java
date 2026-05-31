package com.shebaledger.core.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import java.math.BigDecimal;

/**
 * FraudDetectionConfig
 * INTEGRATED: Mapped to core application.yml.
 * This file holds all heuristic limits and AI model metadata used by the engine.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "fraud")
public class FraudDetectionConfig {

    // --- HEURISTIC THRESHOLDS ---
    // Max transactions allowed per window before flagging 
    private int velocityLimit = 10;
    
    // Max transactions allowed in a single offline sync batch 
    private int batchSizeLimit = 100;
    
    // Deviation limit for Benford's Law statistical analysis 
    private double benfordDeviationLimit = 0.15;
    
    // Decimal threshold for identifying "Round Number" cash-out patterns 
    private BigDecimal roundNumberThreshold = new BigDecimal("0.20");
    
    // Threshold (0.0 - 1.0) where the system automatically suspends a user
    private double autoSuspensionThreshold = 0.85;
    
    // Minutes to wait before sending another alert for the same user
    private int alertCooldownMinutes = 30;
    
    // Max different users allowed to sync from the same hardware ID
    private int maxSharedDevices = 2;
    
    // Flag to require National ID verification for high-risk flags
    private boolean enableNationalIdStepUp = true;

    // --- MULTI-TENANT CONFIGURATION ---
    // Fallback to global rules if tenant-specific rules are absent
    private boolean allowGlobalFallback = true;

    // --- AI MODEL NESTED CONFIG ---
    private ModelConfig model = new ModelConfig();

    // Alias kept for backward compatibility with FraudService.checkVelocity()
    public double getAutoBlockScore() {
        return this.autoSuspensionThreshold;
    }

    @Data
    public static class ModelConfig {
        private String path;             // Path to the .json model file
        private Double threshold;        // Confidence score required to alert
        private Double weightMultiplier; // Impact on the total risk score
    }
}
