package com.shebaledger.core.engine.fraud;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.service.XGBoostModelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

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
            
            features[0] = transaction.getStep() != null ? transaction.getStep().floatValue() : 0.0f;
            features[1] = transaction.getAmount().floatValue();
            features[2] = transaction.getOldBalance().floatValue();
            features[3] = transaction.getNewBalance().floatValue();
            features[4] = (float) transaction.getMember().getNumericId(); // Using core numeric mapping
            features[5] = mapTypeToNumeric(transaction.getType());
            features[6] = calculateTimeDelta(transaction);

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
            case "PAYMENT" -> 1.0f;
            case "TRANSFER" -> 2.0f;
            case "CASH_OUT" -> 3.0f;
            case "DEBIT" -> 4.0f;
            default -> 0.0f;
        };
    }

    private float calculateTimeDelta(Transaction tx) {
        // Logic to calculate hours since last transaction for this member
        return tx.getTimeDelta() != null ? tx.getTimeDelta().floatValue() : 0.0f;
    }
}
