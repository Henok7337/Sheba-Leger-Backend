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
    private String lastReason;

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
        // Extracting IDs from the incoming sync payload
        UUID userId = parseUuid(transactionData.get("memberId"), "memberId");
        UUID tenantId = parseUuid(transactionData.get("tenantId"), "tenantId");

        if (userId == null || tenantId == null) {
            return 0.0;
        }

        // OPTIMIZATION: Extract the shared EvaluationContext to avoid N+1 remote database hits during batch synchronization
        int actualTxCount = 0;
        EvaluationContext context = (EvaluationContext) transactionData.get("evaluationContext");

        if (context != null) {
            // Retrieve pre-fetched stats or dynamically compute and cache via context state management
            actualTxCount = context.computeRecentTransactionCountIfAbsent(userId, tenantId, 24, () -> 
                financialCoreClient.getRecentTransactionCount(userId, tenantId, 24)
            );
        } else {
            // Isolated single-transaction runtime execution fallback
            actualTxCount = financialCoreClient.getRecentTransactionCount(userId, tenantId, 24);
        }

        int limit = ((Number) transactionData.getOrDefault("threshold", 10)).intValue();

        if (limit <= 0) {
            log.warn("Velocity rule has a misconfigured threshold of {}; skipping evaluation.", limit);
            return 0.0;
        }

        return calculateRiskForCount(userId, tenantId, actualTxCount, limit);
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
            actualTxCount = financialCoreClient.getRecentTransactionCount(userId, tenantId, 24);
            context.putTxCountByWindow(userId, windowHours, actualTxCount);
        }

        int limit = rule != null ? rule.getThresholdValue().intValue() : 10;
        double riskScore = calculateRiskForCount(userId, tenantId, actualTxCount, limit);

        return FraudAssessment.builder()
                .riskScore(riskScore)
                .reason(lastReason)
                .filterName(getFilterName())
                .build();
    }

    private double calculateRiskForCount(UUID userId, UUID tenantId, int actualTxCount, int limit) {
        if (actualTxCount > limit) {
            this.lastReason = String.format(
                    "VELOCITY LIMIT BREACH: Member has performed %d transactions in 24h, exceeding the rule limit of %d.",
                    actualTxCount, limit
            );

            log.warn("Velocity Breach Detected: User {} in Tenant {}", userId, tenantId);

            double severity = (double) (actualTxCount - limit) / limit;
            return Math.min(1.0, 0.5 + severity);
        }

        this.lastReason = "Velocity within acceptable limits.";
        return 0.0;
    }

    @Override
    public String getReason() {
        return lastReason;
    }
}
