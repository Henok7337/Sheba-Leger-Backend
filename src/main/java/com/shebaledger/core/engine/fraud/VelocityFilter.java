package com.shebaledger.core.engine.fraud;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;

/**
 * VelocityFilter
 * INTEGRATED: Detects high-frequency transaction patterns.
 * RUTHLESS OPTIMIZATION: Replaces Feign Client with direct TransactionRepository access.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VelocityFilter implements RuleFilter {

    private final TransactionRepository transactionRepository;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.VELOCITY;
    }

    @Override
    public FraudAssessment evaluate(Transaction transaction, FraudRule rule) {
        // Extraction of IDs directly from the Core Entity
        var userId = transaction.getMember().getId();
        var groupId = transaction.getGroup().getId();
        
        // Preservation of your 24h window logic
        Instant window = Instant.now().minusSeconds(24 * 3600);
        
        // Querying the "Source of Truth" directly (The local database)
        long actualTxCount = transactionRepository.countByMember_IdAndGroup_IdAndCreatedAtAfter(
                userId, groupId, window
        );
        
        int limit = rule.getThresholdValue().intValue();

        if (actualTxCount > limit) {
            // Preservation of your dynamic severity logic: base 0.5 + overage ratio
            double overage = (double) (actualTxCount - limit) / limit;
            double calculatedScore = Math.min(1.0, 0.5 + overage);

            return FraudAssessment.builder()
                    .riskScore(calculatedScore)
                    .reason(String.format(
                        "VELOCITY LIMIT BREACH: Member has performed %d transactions in 24h, exceeding the limit of %d.", 
                        actualTxCount, limit))
                    .filterName("Velocity_Filter")
                    .build();
        }

        return new FraudAssessment(0.0, "Velocity within normal parameters");
    }
}
