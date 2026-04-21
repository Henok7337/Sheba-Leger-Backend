package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.entity.FraudRule;
import com.shebaledger.fraud_detection.service.XGBoostModelService;
import org.springframework.beans.factory.ObjectProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * XGBoostFilter
 * Integrates the trained machine learning model into the heuristic engine.
 * It maps raw transaction data to the feature vector used during training.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class XGBoostFilter implements RuleFilter {

    private final ObjectProvider<XGBoostModelService> modelServiceProvider;
    private String lastReason;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        // We link this to the BEHAVIORAL category in your FraudRule entity
        return category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public double calculateRisk(Map<String, Object> transactionData, FraudRule rule) {
        try {
            XGBoostModelService modelService = modelServiceProvider.getIfAvailable();
            if (modelService == null) {
                this.lastReason = "AI_MODEL_DISABLED: XGBoost scoring is not enabled in this profile.";
                return 0.0;
            }

            // Mapping features in the EXACT order used during training:
            // [step, amount, oldbalanceOrg, newbalanceOrig, user_id_numeric, type_numeric, time_delta]
            float[] features = new float[7];

            features[0] = Float.parseFloat(transactionData.getOrDefault("step", "0").toString());
            features[1] = Float.parseFloat(transactionData.getOrDefault("amount", "0").toString());
            features[2] = Float.parseFloat(transactionData.getOrDefault("oldbalanceOrg", "0").toString());
            features[3] = Float.parseFloat(transactionData.getOrDefault("newbalanceOrig", "0").toString());
            features[4] = Float.parseFloat(transactionData.getOrDefault("user_id_numeric", "0").toString());
            features[5] = Float.parseFloat(transactionData.getOrDefault("type_numeric", "0").toString());
            features[6] = Float.parseFloat(transactionData.getOrDefault("time_delta", "0").toString());

            boolean isFraud = modelService.isFraudulent(features);

            if (isFraud) {
                this.lastReason = "AI_MODEL_DETECTION: Transaction pattern matches known fraud profiles with >80% confidence.";
                return 1.0; // High risk trigger
            }

            return 0.0;
        } catch (Exception e) {
            log.error("XGBoost Filter mapping error: {}", e.getMessage());
            this.lastReason = "AI_PROCESSING_ERROR: Failed to map features for model evaluation.";
            return 0.0; // Fail-safe: don't block if AI fails
        }
    }

    @Override
    public String getReason() {
        return lastReason;
    }
}

