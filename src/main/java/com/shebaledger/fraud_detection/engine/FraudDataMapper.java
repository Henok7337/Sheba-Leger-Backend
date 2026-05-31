package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.Transaction;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Centralised payload builder for fraud detection pipelines.
 * Converts Transaction entities into the flat maps consumed by RuleFilters.
 */
@Slf4j
@Component
public class FraudDataMapper {

    /** Feature dimension constant used by XGBoostFilter and FraudFeedbackService. */
    public static final int TOTAL_FEATURE_DIMENSIONS = 7;

    /**
     * Maps a Transaction entity to the fraud detection payload map.
     * Includes all fields needed by the registered RuleFilters:
     * - XGBoostFilter uses: memberId, transactionTimestamp, transactionType, amount, originDevice, transaction
     * - AttendanceGateFilter uses: memberId, tenantId, transactionType, meetingId
     * - CollusionDetectionFilter uses: originDevice
     */
    public Map<String, Object> mapTransaction(Transaction transaction) {
        Map<String, Object> payload = new HashMap<>();

        payload.put("txId",                 transaction.getId() != null ? transaction.getId().toString() : null);
        payload.put("memberId",             transaction.getMember()  != null ? transaction.getMember().getId().toString() : null);
        payload.put("tenantId",             transaction.getGroup()   != null ? transaction.getGroup().getId().toString()  : null);
        payload.put("meetingId",            transaction.getMeetingId() != null ? transaction.getMeetingId().toString() : null);
        payload.put("amount",               transaction.getAmount()  != null ? transaction.getAmount().doubleValue() : 0.0);
        payload.put("transactionType",      transaction.getType()    != null ? transaction.getType().name() : "UNKNOWN");
        payload.put("transactionTimestamp", transaction.getTransactionTimestamp());
        payload.put("originDevice",         transaction.getOriginDevice());
        // Pass the entity itself so XGBoostFilter can access it for repository queries
        payload.put("transaction",          transaction);

        log.debug("Mapped transaction {} to fraud payload ({} fields)", transaction.getId(), payload.size());
        return payload;
    }

    /**
     * Maps a batch of transactions for dataset-level analysis (Benford's Law).
     */
    public Map<String, Object> mapTransactionBatch(List<Transaction> transactions) {
        List<Double> amounts = transactions.stream()
            .map(t -> t.getAmount() != null ? t.getAmount().doubleValue() : 0.0)
            .toList();

        Map<String, Object> payload = new HashMap<>();
        payload.put("batchAmounts", amounts);
        payload.put("batchSize",    amounts.size());

        log.debug("Mapped {} transactions to batch payload", amounts.size());
        return payload;
    }

    /**
     * Enriches an existing payload with a rule-specific threshold value.
     */
    public Map<String, Object> enrichWithRule(Map<String, Object> payload, double threshold) {
        Map<String, Object> enriched = new HashMap<>(payload);
        enriched.put("threshold", threshold);
        return enriched;
    }
}
