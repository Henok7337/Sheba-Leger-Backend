package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;

import java.util.List;
import java.util.Map;

/**
 * Contract for all fraud detection rule filters.
 *
 * <p>Each filter is responsible for one detection category (BEHAVIORAL, BENFORD,
 * INTEGRITY, COLLUSION, LIMIT). The engine calls {@link #calculateRisk} for every
 * active rule whose category the filter supports, passing a flat payload map that
 * already contains the threshold value under key {@code "threshold"}.
 *
 * <p>Thread-safety: implementations MUST NOT store mutable per-evaluation state
 * as instance fields. All result data is returned inside the {@link FraudAssessment}.
 */
public interface RuleFilter {

    /** Returns true if this filter handles the given rule category. */
    boolean supports(FraudRule.RuleCategory category);

    /**
     * Evaluates the transaction payload and returns a risk assessment.
     * Risk score is in [0.0, 1.0]. Reason must be non-null when score > 0.
     * Implementations must be stateless and thread-safe.
     */
    FraudAssessment calculateRisk(Map<String, Object> transactionData);

    /**
     * Processes a batch of transactions for dataset-level analysis (e.g. Benford).
     * Returns a zero-risk assessment by default — override in batch-capable filters.
     */
    default FraudAssessment evaluateDataset(List<Transaction> transactions, FraudRule rule) {
        return FraudAssessment.builder()
                .riskScore(0.0)
                .reason("Batch evaluation not supported for " + getFilterName())
                .filterName(getFilterName())
                .build();
    }

    /** Human-readable name for logging and dashboard attribution. */
    default String getFilterName() {
        return this.getClass().getSimpleName();
    }
}
