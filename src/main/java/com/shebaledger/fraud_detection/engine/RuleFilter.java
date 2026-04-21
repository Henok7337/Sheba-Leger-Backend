package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.entity.FraudRule;
import java.util.Map;

public interface RuleFilter {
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

