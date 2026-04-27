package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * FraudDataMapper
 * UTILITY: Centralized payload mapping for fraud detection decoupling.
 * Converts Core Entities to standardized Map payloads for microservice compatibility.
 */
@Slf4j
@Component
public class FraudDataMapper {

    /**
     * Maps a Transaction entity to a fraud detection payload.
     * Includes all fields needed for XGBoost, velocity checks, and behavioral analysis.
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