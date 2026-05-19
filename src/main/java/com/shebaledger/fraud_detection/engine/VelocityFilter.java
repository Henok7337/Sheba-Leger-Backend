package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.fraud_detection.client.FinancialCoreClient;
import com.shebaledger.fraud_detection.engine.EvaluationContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class VelocityFilter implements RuleFilter {

    private final FinancialCoreClient financialCoreClient;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.VELOCITY;
    }

    private UUID parseUuid(Object value, String fieldName) {
        if (value == null) {
            log.warn("Skipping velocity rule evaluation: missing {} in transaction payload", fieldName);
            return null;
        }

        String rawValue = value.toString();
        if (rawValue.isBlank()) {
            log.warn("Skipping velocity rule evaluation: blank {} in transaction payload", fieldName);
            return null;
        }

        try {
            return UUID.fromString(rawValue);
        } catch (IllegalArgumentException ex) {
            log.warn("Skipping velocity rule evaluation: invalid UUID format for {}: {}", fieldName, rawValue);
            return null;
        }
    }

    @Override
    public double calculateRisk(Map<String, Object> transactionData) {
        UUID userId = parseUuid(transactionData.get("memberId"), "memberId");
        UUID tenantId = parseUuid(transactionData.get("tenantId"), "tenantId");

        if (userId == null || tenantId == null) {
            return 0.0;
        }

        int actualTxCount;
        try {
            actualTxCount = financialCoreClient.getRecentTransactionCount(userId, tenantId, 24);
        } catch (Exception e) {
            log.error("Failed to fetch transaction velocity counts from Financial Core for user {}: {}", userId, e.getMessage());
            return 0.0; // Fallback to safe state to prioritize system uptime under degraded network conditions
        }

        int limit = ((Number) transactionData.getOrDefault("threshold", 10)).intValue();

        if (limit <= 0) {
            log.warn("Velocity rule has a misconfigured threshold of {}; skipping evaluation.", limit);
            return 0.0;
        }

        return evaluateRiskValue(userId, tenantId, actualTxCount, limit).riskScore();
    }

    @Override
    public FraudAssessment evaluateWithContext(Transaction transaction, FraudRule rule, EvaluationContext context) {
        if (transaction == null || transaction.getMember() == null || transaction.getGroup() == null) {
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("Missing transaction or identity context")
                    .filterName(getFilterName())
                    .build();
        }

        UUID userId = transaction.getMember().getId();
        UUID tenantId = transaction.getGroup().getId();
        long windowHours = 24;

        Long cachedCount = context.getTxCountByWindow(userId, windowHours);
        int actualTxCount;
        if (cachedCount != null) {
            actualTxCount = cachedCount.intValue();
        } else {
            try {
                actualTxCount = financialCoreClient.getRecentTransactionCount(userId, tenantId, 24);
                context.putTxCountByWindow(userId, windowHours, actualTxCount);
            } catch (Exception e) {
                log.error("Resilience Fallback: Network or core client timeout while checking velocity for user {}: {}", userId, e.getMessage());
                return FraudAssessment.builder()
                        .riskScore(0.0)
                        .reason("Velocity evaluation bypassed due to client connection failure.")
                        .filterName(getFilterName())
                        .build();
            }
        }

        int limit = rule != null && rule.getThresholdValue() != null ? rule.getThresholdValue().intValue() : 10;
        VelocityResult result = evaluateRiskValue(userId, tenantId, actualTxCount, limit);

        return FraudAssessment.builder()
                .riskScore(result.riskScore())
                .reason(result.reason())
                .filterName(getFilterName())
                .build();
    }

    /**
     * Internal Pure Function removing shared instance mutable states to ensure absolute thread safety.
     */
    private VelocityResult evaluateRiskValue(UUID userId, UUID tenantId, int actualTxCount, int limit) {
        if (actualTxCount > limit) {
            String breachReason = String.format(
                    "VELOCITY LIMIT BREACH: Member has performed %d transactions in 24h, exceeding the rule limit of %d.",
                    actualTxCount, limit
            );

            log.warn("Velocity Breach Detected: User {} in Tenant {}", userId, tenantId);

            double severity = (double) (actualTxCount - limit) / limit;
            double riskScore = Math.min(1.0, 0.5 + severity);
            return new VelocityResult(riskScore, breachReason);
        }

        return new VelocityResult(0.0, "Velocity within acceptable limits.");
    }

    @Override
    public String getReason() {
        // Safe global fallback. Modern contextual evaluations use localized reasons inside the returned FraudAssessment block.
        return "Velocity evaluation state summary.";
    }

    @Override
    public String getFilterName() {
        return "VelocityFilter";
    }

    /**
     * Local immutable transport record to prevent singleton cross-thread state contamination.
     */
    private record VelocityResult(double riskScore, String reason) {}
}
