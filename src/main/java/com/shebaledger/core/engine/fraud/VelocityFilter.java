package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.client.FinancialCoreClient;
import com.shebaledger.fraud_detection.entity.FraudRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * VelocityFilter
 * FIX: Server-Side Truth Verification.
 * Queries the Financial Core service directly to get the REAL number of 
 * transactions performed, preventing bypass via payload manipulation 
 * or lack of previous alerts.
 */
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

    @Override
    public double calculateRisk(Map<String, Object> transactionData, FraudRule rule) {
        // Extracting IDs from the incoming sync payload
        UUID userId = UUID.fromString(transactionData.get("memberId").toString());
        UUID tenantId = UUID.fromString(transactionData.get("tenantId").toString());
        
        // FIX: Requesting the actual transaction count from the Ledger for the last 24 hours.
        // We do not trust 'recentTxCount' in the payload, nor just local alerts.
        int actualTxCount = financialCoreClient.getRecentTransactionCount(userId, tenantId, 24);
        
        int limit = rule.getThresholdValue().intValue();

        if (actualTxCount > limit) {
            this.lastReason = String.format(
                "VELOCITY LIMIT BREACH: Member has performed %d transactions in 24h, exceeding the rule limit of %d.", 
                actualTxCount, limit
            );
            
            log.warn("Velocity Breach Detected: User {} in Tenant {}", userId, tenantId);

            // Risk calculation: base risk of 0.5 + dynamic severity based on overage
            double severity = (double) (actualTxCount - limit) / limit;
            return Math.min(1.0, 0.5 + severity); 
        }

        return 0.0;
    }

    @Override
    public String getReason() {
        return lastReason;
    }
}
