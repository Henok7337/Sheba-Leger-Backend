package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.entity.FraudRule;
import java.util.Map;

/**
 * RuleFilter Interface
 * Defines the contract for all specific anomaly detection filters.
 * Each implementation represents a specific heuristic (Velocity, Benford, etc.)
 * as described in the Security Risk Analysis Framework.
 */
public interface RuleFilter {

    /**
     * Determines if this filter should handle the given rule category.
     * @param category The category from the FraudRule entity.
     * @return true if the filter can process this category.
     */
    boolean supports(FraudRule.RuleCategory category);

    /**
     * Executes the specific heuristic logic against the transaction data.
     * @param transactionData Map containing transaction details (amount, deviceId, etc.)
     * @param rule The specific rule configuration and threshold.
     * @return A risk weight between 0.0 and 1.0. 0.0 means no risk.
     */
    double calculateRisk(Map<String, Object> transactionData, FraudRule rule);

    /**
     * Provides a human-readable reason for the risk score generated.
     * Used for the "Explainable AI" component in the FraudAlert.
     * @return String explanation.
     */
    String getReason();
}
