package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoField;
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
        payload.put("txId", transaction.getId() != null ? transaction.getId().toString() : null);
        payload.put("memberId", transaction.getMember() != null ? transaction.getMember().getId().toString() : null);
        payload.put("tenantId", transaction.getGroup() != null ? transaction.getGroup().getId().toString() : null);
        payload.put("meetingId", transaction.getMeetingId() != null ? transaction.getMeetingId().toString() : null);

        // Financial data
        double amount = transaction.getAmount() != null ? transaction.getAmount().doubleValue() : 0.0;
        payload.put("amount", amount);
        payload.put("type", transaction.getType() != null ? transaction.getType().name() : null);

        // Timestamps
        payload.put("transactionTimestamp", transaction.getTransactionTimestamp() != null ?
            transaction.getTransactionTimestamp().toString() : null);

        // Additional metadata
        payload.put("originDevice", transaction.getOriginDevice());

        // XGBoost specific mappings (Populating features expected by XGBoostFilter)
        // 1. Calculate a step value (e.g., hour of the month or absolute hour offset from epoch)
        long step = 0;
        long timeDelta = 0;
        if (transaction.getTransactionTimestamp() != null) {
            // Using hour-of-month or epoch hour to populate 'step' for the ML time dimension
            step = transaction.getTransactionTimestamp().getLong(ChronoField.EPOCH_DAY) * 24 
                   + transaction.getTransactionTimestamp().get(ChronoField.HOUR_OF_DAY);
            
            // Map 'time_delta' as seconds within the day or epoch offset for relative behavioral intervals
            timeDelta = transaction.getTransactionTimestamp().get(ChronoField.SECOND_OF_DAY);
        }
        payload.put("step", (double) step);
        payload.put("time_delta", (double) timeDelta);

        // 2. Extract historical / dynamic balance contexts
        // If your Transaction entity doesn't explicitly track transient ledger snapshots, 
        // calculate standard snapshots or pass the transaction volume boundary markers.
        double currentMemberBalance = 0.0;
        if (transaction.getMember() != null && transaction.getMember().getBalanceSnapshot() != null) {
            currentMemberBalance = transaction.getMember().getBalanceSnapshot().doubleValue();
        }
        
        // Populate balance tracking features required by XGBoostFilter feature structure
        payload.put("oldbalanceOrg", currentMemberBalance);
        // Compute structural vector simulation after transaction execution
        double newBalance = (transaction.getType() != null && 
            (transaction.getType().name().contains("WITHDRAW") || transaction.getType().name().contains("DEBIT"))) 
            ? (currentMemberBalance - amount) : (currentMemberBalance + amount);
        payload.put("newbalanceOrig", newBalance);

        // 3. User numerical extraction
        double userIdNumeric = 0.0;
        if (transaction.getMember() != null && transaction.getMember().getId() != null) {
            // Convert UUID hashcode cleanly to a positive float/double feature coordinate
            userIdNumeric = Math.abs(transaction.getMember().getId().hashCode());
        }
        payload.put("user_id_numeric", userIdNumeric);

        // 4. Type numeric translation
        double typeNumericVal = 0.0;
        if (transaction.getType() != null) {
            typeNumericVal = switch (transaction.getType().name()) {
                case "SAVING", "DEPOSIT" -> 1.0;
                case "WITHDRAWAL", "DEBIT" -> 2.0;
                case "LOAN_REPAYMENT" -> 3.0;
                case "LOAN_DISBURSEMENT" -> 4.0;
                default -> 0.0;
            };
        }
        payload.put("type_numeric", typeNumericVal);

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
