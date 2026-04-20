package com.shebaledger.core.engine.fraud;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.service.XGBoostModelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

/**
 * XGBoostFilter
 * INTEGRATED: Implementation of RuleFilter using the 7-feature vector logic.
 * Maps Core Transaction fields to the exact float array used during training.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class XGBoostFilter implements RuleFilter {

    private final XGBoostModelService modelService;
    private final TransactionRepository transactionRepository;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        // Linked to BEHAVIORAL category per original source
        return category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public FraudAssessment evaluate(Transaction transaction, FraudRule rule) {
        try {
            // Preservation of original feature vector order:
            // [0:step, 1:amount, 2:oldbalanceOrg, 3:newbalanceOrig, 4:user_id, 5:type, 6:time_delta]
            float[] features = new float[7];
            
            // Calculate step as transaction count before this one + 1
            long step = transactionRepository.getTransactionCountBefore(transaction.getMember().getId(), transaction.getTransactionTimestamp()) + 1;
            features[0] = (float) step;
            
            features[1] = transaction.getAmount().floatValue();
            
            // Old balance before this transaction
            BigDecimal oldBalance = transactionRepository.getBalanceBeforeTransaction(transaction.getMember().getId(), transaction.getTransactionTimestamp());
            features[2] = oldBalance != null ? oldBalance.floatValue() : 0.0f;
            
            // New balance after this transaction
            BigDecimal amountChange = getAmountChange(transaction);
            BigDecimal newBalance = (oldBalance != null ? oldBalance : BigDecimal.ZERO).add(amountChange);
            features[3] = newBalance.floatValue();
            
            features[4] = mapMemberToNumericId(transaction);
            features[5] = mapTypeToNumeric(transaction.getType().name());
            
            // Time delta in hours since last transaction
            Instant lastTime = transactionRepository.getLastTransactionTime(transaction.getMember().getId(), transaction.getTransactionTimestamp());
            float timeDelta = 0.0f;
            if (lastTime != null) {
                Duration duration = Duration.between(lastTime, transaction.getTransactionTimestamp());
                timeDelta = (float) duration.toHours();
            }
            features[6] = timeDelta;

            boolean isFraud = modelService.isFraudulent(features);

            if (isFraud) {
                return FraudAssessment.builder()
                        .riskScore(1.0)
                        .reason("AI_MODEL_DETECTION: Transaction pattern matches known fraud profiles with >80% confidence.")
                        .filterName("XGBoost_Filter")
                        .build();
            }

            return new FraudAssessment(0.0, "Normal behavior pattern");

        } catch (Exception e) {
            log.error("XGBoost mapping failure for transaction {}: {}", transaction.getId(), e.getMessage());
            return new FraudAssessment(0.0, "AI_PROCESSING_ERROR: Mapping failed");
        }
    }

    private float mapTypeToNumeric(String type) {
        return switch (type) {
            case "SAVING", "DEPOSIT" -> 1.0f; // PAYMENT equivalent
            case "REPAYMENT" -> 2.0f; // TRANSFER
            case "WITHDRAWAL" -> 3.0f; // CASH_OUT
            case "FINE", "SHARE_OUT" -> 4.0f; // DEBIT
            default -> 0.0f;
        };
    }

    private BigDecimal getAmountChange(Transaction transaction) {
        return switch (transaction.getType()) {
            case SAVING, DEPOSIT -> transaction.getAmount();
            case WITHDRAWAL, REPAYMENT, FINE, SHARE_OUT -> transaction.getAmount().negate();
        };
    }

    private float mapMemberToNumericId(Transaction transaction) {
        if (transaction.getMember() == null || transaction.getMember().getId() == null) {
            return 0.0f;
        }
        int raw = transaction.getMember().getId().hashCode();
        return Math.abs(raw == Integer.MIN_VALUE ? raw + 1 : raw) % 1000;
    }
}
