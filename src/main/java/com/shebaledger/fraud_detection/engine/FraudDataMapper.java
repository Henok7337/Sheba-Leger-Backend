package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * FraudDataMapper
 * UTILITY: Centralized payload mapping and native feature engineering for fraud detection decoupling.
 * Concurrently supports generic Map payloads and primitive float vector matrices for the native Java XGBoost runtime.
 */
@Slf4j
@Component
public class FraudDataMapper {

    // Central structural constant dictating the dimensions of the XGBoost DMatrix vectors
    public static final int TOTAL_FEATURE_DIMENSIONS = 7;

    /**
     * Converts a raw Core Transaction into a fixed-width engineered feature primitive vector.
     * This ensures the training engine and inference engine calculate data parameters identically.
     *
     * Feature Array Map layout:
     * [0] -> Normalized Transaction Amount (scaled relative to standard micro-lending baselines)
     * [1] -> Time-of-day Sinusoidal Encoding (captures high-risk odd-hour velocity spikes)
     * [2] -> Time-of-day Cosinusoidal Encoding
     * [3] -> Transaction Day-of-week context indicator (0.0 for weekdays, 1.0 for weekends)
     * [4] -> Historical Member Velocity Score (derived representation)
     * [5] -> Geographic/IP Risk Baseline weight
     * [6] -> Account Tenant Context Hash Index representation
     *
     * @return float[7] containing the structural feature mapping.
     */
    public float[] mapToFeatureVector(Transaction transaction, double historicalVelocity, double geographicRiskWeight) {
        float[] features = new float[TOTAL_FEATURE_DIMENSIONS];

        try {
            // 1. Scale transaction size (Assume a base reference point of 10,000 for standard ledger distribution)
            double amount = transaction.getAmount() != null ? transaction.getAmount().doubleValue() : 0.0;
            features[0] = (float) (amount / 10000.0);

            // 2. Continuous cyclical encoding of transaction timestamp properties
            Instant rawTimestamp = transaction.getTransactionTimestamp();
            LocalDateTime timestamp = rawTimestamp != null ? 
                    LocalDateTime.ofInstant(rawTimestamp, ZoneId.systemDefault()) : LocalDateTime.now();
            
            LocalTime time = timestamp.toLocalTime();
            double secondsInDay = time.toSecondOfDay();
            double totalSecondsInDay = 86400.0;
            
            features[1] = (float) Math.sin(2 * Math.PI * secondsInDay / totalSecondsInDay);
            features[2] = (float) Math.cos(2 * Math.PI * secondsInDay / totalSecondsInDay);

            // 3. Weekend velocity tracking flag
            int dayOfWeek = timestamp.getDayOfWeek().getValue(); // 1 (Monday) to 7 (Sunday)
            features[3] = (dayOfWeek >= 6) ? 1.0f : 0.0f;

            // 4. Bind historical transaction velocity aggregates
            features[4] = (float) historicalVelocity;

            // 5. Apply geographic risk profiling weights
            features[5] = (float) geographicRiskWeight;

            // 6. Project tenant context uniqueness as a normalized matrix hash index
            UUID tenantId = transaction.getGroup() != null ? transaction.getGroup().getId() : null;
            features[6] = tenantId != null ? (float) (Math.abs(tenantId.hashCode()) % 100) / 100.0f : 0.0f;

        } catch (Exception e) {
            log.error("Feature mapping pipeline encountered an extraction anomaly: {}", e.getMessage());
            // Safe fallback configuration matrix to maintain system availability
            return new float[TOTAL_FEATURE_DIMENSIONS];
        }

        return features;
    }

    /**
     * Maps a Transaction entity to a fraud detection payload.
     * Includes all fields needed for backward compatibility or serialization contexts.
     */
    public Map<String, Object> mapTransaction(Transaction transaction) {
        Map<String, Object> payload = new HashMap<>();

        // Core identifiers
        payload.put("txId", transaction.getId().toString());
        payload.put("memberId", transaction.getMember() != null ? transaction.getMember().getId().toString() : null);
        payload.put("tenantId", transaction.getGroup() != null ? transaction.getGroup().getId().toString() : null);
        payload.put("meetingId", transaction.getMeetingId() != null ? transaction.getMeetingId().toString() : null);

        // Financial data
        payload.put("amount", transaction.getAmount() != null ? transaction.getAmount().doubleValue() : 0.0);
        payload.put("type", transaction.getType() != null ? transaction.getType().name() : null);

        // XGBoost specific mappings (extend as needed)
        payload.put("type_numeric", transaction.getType() != null ? transaction.getType().name() : "UNKNOWN");

        // Timestamps
        payload.put("transactionTimestamp", transaction.getTransactionTimestamp() != null ?
            transaction.getTransactionTimestamp().toString() : null);

        // Additional metadata
        payload.put("originDevice", transaction.getOriginDevice());

        log.debug("Mapped transaction {} to fraud payload with {} fields", transaction.getId(), payload.size());
        return payload;
    }

    /**
     * Maps a batch of transactions for dataset-level analysis (Benford, etc.)
     */
    public Map<String, Object> mapTransactionBatch(java.util.List<Transaction> transactions) {
        Map<String, Object> payload = new HashMap<>();

        // Extract amounts for statistical analysis
        java.util.List<Double> amounts = transactions.stream()
            .map(t -> t.getAmount() != null ? t.getAmount().doubleValue() : 0.0)
            .toList();

        payload.put("batchAmounts", amounts);
        payload.put("batchSize", amounts.size());

        log.debug("Mapped {} transactions to batch payload", transactions.size());
        return payload;
    }

    /**
     * Enriches a payload with rule-specific data (thresholds, etc.)
     */
    public Map<String, Object> enrichWithRule(Map<String, Object> payload, double threshold) {
        Map<String, Object> enriched = new HashMap<>(payload);
        enriched.put("threshold", threshold);
        return enriched;
    }
}
