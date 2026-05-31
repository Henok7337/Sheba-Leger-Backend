package com.shebaledger.fraud_detection.engine;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.service.XGBoostModelService;
import com.shebaledger.fraud_detection.service.ModelDriftMonitorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Runs the XGBoost fraud model against per-transaction feature vectors.
 * Features are derived from existing VSLA transaction data to match the PaySim
 * training feature order exactly (see sheba_Fraud_AI.ipynb, final_cols):
 *
 * [0] step           — transaction count before this one for the member
 * [1] type_numeric   — PaySim-compatible type code: CASH_IN=1, TRANSFER=2, PAYMENT=3, CASH_OUT=4
 * [2] amount         — transaction amount
 * [3] oldbalanceOrg  — member's running balance immediately before this transaction
 * [4] newbalanceOrig — member's projected balance after this transaction
 * [5] user_id_num    — stable numeric hash of the member UUID
 * [6] time_delta     — seconds elapsed since the member's previous transaction (0 if first)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class XGBoostFilter implements RuleFilter {

    private final ObjectProvider<XGBoostModelService> modelServiceProvider;
    private final TransactionRepository transactionRepository;
    private final ModelDriftMonitorService driftMonitor;
    private final ObjectMapper objectMapper;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public FraudAssessment calculateRisk(Map<String, Object> transactionData) {
        XGBoostModelService modelService = modelServiceProvider.getIfAvailable();
        if (modelService == null || !modelService.isModelLoaded()) {
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("AI_MODEL_DISABLED: XGBoost model is not loaded in this profile.")
                    .filterName(getFilterName())
                    .build();
        }

        try {
            float[] features = buildFeatureVector(transactionData);
            float probability      = modelService.predict(features);
            float fraudThreshold   = modelService.getThreshold(); // dynamically updated after each retrain

            // Feed every prediction into the drift monitor (single predict call reused below)
            driftMonitor.trackInferenceMetric(probability);

            // Uncertain zone [0.4, threshold): model is not confident — flag for human review
            if (probability >= 0.4f && probability < fraudThreshold) {
                FraudAssessment assessment = FraudAssessment.builder()
                        .riskScore(0.5)
                        .reason(String.format(
                            "AI_UNCERTAIN: model confidence is borderline (%.1f%%). Requires human review.",
                            probability * 100))
                        .filterName(getFilterName())
                        .uncertain(true)
                        .build();
                assessment.setEvidenceData(buildEvidenceJson(features, probability));
                return assessment;
            }

            if (probability >= fraudThreshold) {
                FraudAssessment assessment = FraudAssessment.builder()
                        .riskScore(probability)
                        .reason(String.format(
                            "AI_MODEL_DETECTION: transaction matches known fraud patterns with %.1f%% confidence.",
                            probability * 100))
                        .filterName(getFilterName())
                        .build();
                assessment.setEvidenceData(buildEvidenceJson(features, probability));
                return assessment;
            }

            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("AI model: no fraud pattern detected.")
                    .filterName(getFilterName())
                    .build();

        } catch (Exception e) {
            log.error("XGBoostFilter evaluation error: {}", e.getMessage());
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("AI_PROCESSING_ERROR: feature evaluation failed; failing safe.")
                    .filterName(getFilterName())
                    .build();
        }
    }

    private float[] buildFeatureVector(Map<String, Object> data) {
        float[] features = new float[7];

        // Resolve member UUID and transaction timestamp from payload
        UUID memberId = parseUuid(data.get("memberId"));
        Instant timestamp = parseInstant(data.get("transactionTimestamp"));
        double amount = toDouble(data.get("amount"));

        if (memberId == null || timestamp == null) {
            log.warn("XGBoostFilter: missing memberId or timestamp — using zero-vector fallback");
            return features;
        }

        String txType = data.get("transactionType") != null ? data.get("transactionType").toString() : "";
        boolean isDebit = "WITHDRAWAL".equals(txType) || "REPAYMENT".equals(txType)
                || "FINE".equals(txType) || "SHARE_OUT".equals(txType);

        // Feature order matches the training notebook exactly:
        // [step, type_numeric, amount, oldbalanceOrg, newbalanceOrig, user_id_numeric, time_delta]

        // [0] step — number of transactions this member made before this one
        long txCountBefore = transactionRepository.getTransactionCountBefore(memberId, timestamp);
        features[0] = (float) txCountBefore;

        // [1] type_numeric — PaySim-compatible encoding (CASH_IN=1, TRANSFER=2, PAYMENT=3, CASH_OUT=4)
        features[1] = (float) typeOrdinal(txType);

        // [2] amount
        features[2] = (float) amount;

        // [3] oldbalanceOrg — running balance immediately before this transaction
        BigDecimal oldBalance = transactionRepository.getBalanceBeforeTransaction(memberId, timestamp);
        features[3] = oldBalance != null ? oldBalance.floatValue() : 0.0f;

        // [4] newbalanceOrig — projected balance after transaction
        features[4] = features[3] + (isDebit ? -(float) amount : (float) amount);

        // [5] user_id_numeric — stable hash of the member UUID
        features[5] = (float) (Math.abs(memberId.hashCode()) % 1_000_000);

        // [6] time_delta — seconds since the member's previous transaction (matches training: step_diff * 3600)
        Instant lastTx = transactionRepository.getLastTransactionTime(memberId, timestamp);
        if (lastTx != null) {
            long seconds = timestamp.getEpochSecond() - lastTx.getEpochSecond();
            features[6] = (float) seconds;
        }

        return features;
    }

    private UUID parseUuid(Object value) {
        if (value == null) return null;
        try { return UUID.fromString(value.toString()); } catch (Exception e) { return null; }
    }

    private Instant parseInstant(Object value) {
        if (value == null) return null;
        try {
            if (value instanceof Instant i) return i;
            return Instant.parse(value.toString());
        } catch (Exception e) { return null; }
    }

    private double toDouble(Object value) {
        if (value == null) return 0.0;
        try { return Double.parseDouble(value.toString()); } catch (Exception e) { return 0.0; }
    }

    /** Serialises the feature vector and raw model score to a JSON snapshot for active learning. */
    private com.fasterxml.jackson.databind.JsonNode buildEvidenceJson(float[] features, float modelScore) {
        try {
            ArrayNode featureArray = objectMapper.createArrayNode();
            for (float f : features) featureArray.add(f);
            ObjectNode evidence = objectMapper.createObjectNode();
            evidence.set("ai_features", featureArray);
            evidence.put("model_score", modelScore);
            return evidence;
        } catch (Exception e) {
            log.warn("Failed to build evidence JSON: {}", e.getMessage());
            return null;
        }
    }

    // Maps VSLA transaction types to their PaySim-equivalent numeric codes used during training.
    // Training dataset: CASH_IN=1, TRANSFER=2, PAYMENT=3, CASH_OUT=4
    private int typeOrdinal(String typeName) {
        return switch (typeName) {
            case "SAVING", "DEPOSIT"       -> 1; // CASH_IN  — inbound contribution
            case "REPAYMENT", "FINE"       -> 3; // PAYMENT  — outbound loan/penalty payment
            case "WITHDRAWAL", "SHARE_OUT" -> 4; // CASH_OUT — member withdrawal
            default                        -> 1; // default to CASH_IN
        };
    }
}
