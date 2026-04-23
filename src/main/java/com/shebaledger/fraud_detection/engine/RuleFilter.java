package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.model.FraudAssessment;

/**
 * RuleFilter Interface
 * INTEGRATED: Defines the contract for all anomaly detection filters.
 * Operates directly on Core Entities to eliminate Map-parsing overhead.
 */
public interface RuleFilter {

    /**
     * Determines if this filter should handle the given rule category.
     */
    boolean supports(FraudRule.RuleCategory category);

    /**
     * Executes logic against the actual Transaction entity.
     * Returns a FraudAssessment containing the risk score (0.0 - 1.0) and the reason.
     * 
     * Optional: Pass EvaluationContext to provide pre-fetched data and avoid N+1 queries.
     */
    FraudAssessment evaluate(Transaction transaction, FraudRule rule);

    /**
     * Extended evaluate with optional context for batch/scheduled analysis.
     * If context is provided, filters should check it before querying the database.
     * Default implementation delegates to evaluate(transaction, rule).
     */
    default FraudAssessment evaluateWithContext(Transaction transaction, FraudRule rule, EvaluationContext context) {
        return evaluate(transaction, rule);
    }

    /**
     * Optional filter metadata used by the evaluation engine.
     */
    default String getFilterName() {
        return this.getClass().getSimpleName();
    }
}
