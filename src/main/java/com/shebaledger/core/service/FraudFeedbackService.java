package com.shebaledger.core.service;

import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.service.XGBoostModelService;
import com.shebaledger.fraud_detection.engine.FraudDataMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
// Note: List import retained for getAlertsAwaitingFeedback() return type

/**
 * FraudFeedbackService
 * ACTIVE LEARNING: Collects and processes feedback on fraud alert accuracy.
 * Loops back raw data corrections directly into the native in-memory learning registers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudFeedbackService {

    private final FraudAlertRepository fraudAlertRepository;
    private final XGBoostModelService xgBoostModelService;

    /**
     * Records feedback on a fraud alert's accuracy.
     */
    @Transactional
    public boolean recordFeedback(UUID alertId, String userId, boolean isConfirmedFraud, String note) {
        Optional<FraudAlert> alertOpt = fraudAlertRepository.findById(alertId);
        if (alertOpt.isEmpty()) {
            log.warn("Feedback attempt for non-existent alert: {}", alertId);
            return false;
        }

        FraudAlert alert = alertOpt.get();

        // Prevent double feedback
        if (alert.getConfirmedFraud() != null) {
            log.warn("Alert {} already has feedback recorded", alertId);
            return false;
        }

        alert.setConfirmedFraud(isConfirmedFraud);
        alert.setFeedbackProvidedBy(userId);
        alert.setFeedbackProvidedAt(Instant.now());
        alert.setFeedbackNote(note);

        fraudAlertRepository.save(alert);

        log.info("Feedback recorded for alert {}: confirmedFraud={}, by={}", alertId, isConfirmedFraud, userId);

        if (alert.getEvidenceData() != null) {
            float[] features = extractFeaturesFromEvidence(alert.getEvidenceData());
            if (features != null) {
                xgBoostModelService.addTrainingExample(features, isConfirmedFraud);
                log.debug("Added verified alert {} as training example to active learning buffer", alertId);

                // Trigger retraining only when both classes have enough high-confidence examples.
                // This ensures the model sees a meaningful, balanced signal rather than retraining
                // on every single feedback click.
                if (xgBoostModelService.hasEnoughConfidentSamples()) {
                    log.info("Retraining threshold reached — triggering incremental model update.");
                    xgBoostModelService.performPeriodicRetraining();
                }
            }
        }

        return true;
    }

    private float[] extractFeaturesFromEvidence(com.fasterxml.jackson.databind.JsonNode evidenceData) {
        if (!evidenceData.has("ai_features")) {
            return null;
        }

        try {
            com.fasterxml.jackson.databind.JsonNode featuresNode = evidenceData.get("ai_features");
            if (!featuresNode.isArray()) {
                log.warn("ai_features field is not a JSON array — rejecting payload for safety");
                return null;
            }

            // Dimensional guard check to guarantee feature-matrix alignment stability
            if (featuresNode.size() != FraudDataMapper.TOTAL_FEATURE_DIMENSIONS) {
                log.warn("Feature dimensionality skew detected: Json size is {} but model expects {}. Rejecting vector.",
                        featuresNode.size(), FraudDataMapper.TOTAL_FEATURE_DIMENSIONS);
                return null;
            }

            float[] features = new float[featuresNode.size()];
            for (int i = 0; i < featuresNode.size(); i++) {
                com.fasterxml.jackson.databind.JsonNode elementNode = featuresNode.get(i);
                
                // SECURITY: Strict type checking — only accept numeric types, not objects or arrays
                if (!elementNode.isNumber()) {
                    log.warn("ai_features[{}] is not a number (type: {}) — rejecting feature vector for safety", i, elementNode.getNodeType());
                    return null;
                }
                
                // Safe extraction with explicit type validation
                double rawValue = elementNode.asDouble();
                float value = (float) rawValue;
                if (!Float.isFinite(value)) {
                    log.warn("ai_features[{}] is not finite ({}). Rejecting feature vector for safety.", i, rawValue);
                    return null;
                }
                features[i] = value;
            }
            return features;
        } catch (Exception e) {
            log.warn("Unable to extract AI features from evidence data: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Gets alerts awaiting feedback for active learning.
     */
    public List<FraudAlert> getAlertsAwaitingFeedback() {
        return fraudAlertRepository.findByConfirmedFraudIsNullAndIsActiveTrue();
    }

    /**
     * Calculates feedback statistics for model improvement using indexed count queries.
     */
    public FeedbackStats calculateFeedbackStats() {
        long totalAlerts    = fraudAlertRepository.count();
        long totalFeedback  = fraudAlertRepository.countAllWithFeedback();
        long truePositives  = fraudAlertRepository.countAllConfirmedFraud();
        long falsePositives = totalFeedback - truePositives;
        return new FeedbackStats(totalAlerts, totalFeedback, truePositives, falsePositives);
    }

    /**
     * Data class for feedback statistics.
     */
    public static class FeedbackStats {
        public final long totalAlerts;
        public final long totalFeedback;
        public final long truePositives;
        public final long falsePositives;
        public final double feedbackRate;
        public final double precision;

        public FeedbackStats(long totalAlerts, long totalFeedback, long truePositives, long falsePositives) {
            this.totalAlerts = totalAlerts;
            this.totalFeedback = totalFeedback;
            this.truePositives = truePositives;
            this.falsePositives = falsePositives;
            this.feedbackRate = totalAlerts > 0 ? (double) totalFeedback / totalAlerts : 0.0;
            this.precision = (truePositives + falsePositives) > 0 ?
                (double) truePositives / (truePositives + falsePositives) : 0.0;
        }
    }
}
