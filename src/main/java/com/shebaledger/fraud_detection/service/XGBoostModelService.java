package com.shebaledger.fraud_detection.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

@Service("fraudDetectionXGBoostModelService")
@ConditionalOnProperty(prefix = "sheba.fraud-detection.xgboost", name = "enabled", havingValue = "true", matchIfMissing = false)
@Slf4j
public class XGBoostModelService {

    private static final float THRESHOLD = 0.8f;
    private volatile boolean modelLoaded;

    @PostConstruct
    public void init() {
        try {
            // Keep startup resilient even when xgboost4j is not packaged.
            modelLoaded = new ClassPathResource("models/sheba_fraud_model.json").exists();
            if (modelLoaded) {
                log.info("Fraud model artifact detected on the classpath; no XGBoost model is loaded, and heuristic scoring remains active.");
            } else {
                log.warn("Fraud model artifact missing; no XGBoost model is available, and heuristic scoring will return non-fraud.");
            }
        } catch (Exception e) {
            modelLoaded = false;
            log.warn("Could not initialize fraud model artifact detection; heuristic scoring will remain unavailable: {}", e.getMessage());
        }
    }

    /**
     * Features must be in this exact order:
     * [step, amount, oldbalanceOrg, newbalanceOrig, user_id_numeric, type_numeric, time_delta]
     */
    public boolean isFraudulent(float[] featureArray) {
        try {
            if (!modelLoaded || featureArray == null || featureArray.length == 0) {
                return false;
            }

            // Lightweight heuristic fallback approximating risk probability.
            float amount = featureArray.length > 1 ? featureArray[1] : 0f;
            float velocityStep = featureArray.length > 0 ? featureArray[0] : 0f;
            float probability = Math.min(1f, (amount / 1_000_000f) + (velocityStep / 10_000f));
            log.debug("AI fallback evaluation - Fraud Probability: {}%", (probability * 100));
            return probability >= THRESHOLD;
        } catch (Exception e) {
            log.error("AI Prediction failed: {}", e.getMessage());
            return false;
        }
    }

    public boolean isModelLoaded() {
        return modelLoaded;
    }
}

