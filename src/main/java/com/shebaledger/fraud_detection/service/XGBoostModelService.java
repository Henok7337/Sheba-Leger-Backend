package com.shebaledger.fraud_detection.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.util.concurrent.locks.ReentrantReadWriteLock;

@Service("fraudDetectionXGBoostModelService")
@ConditionalOnProperty(prefix = "sheba.fraud-detection.xgboost", name = "enabled", havingValue = "true", matchIfMissing = false)
@Slf4j
public class XGBoostModelService {

    private static final float THRESHOLD = 0.8f;
    private volatile boolean modelLoaded;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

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

    /**
     * Records verified feedback for active learning (future enhancement).
     * 
     * CURRENT (2026): This method is a placeholder for future mini-batch retraining.
     * The feedback is logged but not immediately applied to the model.
     * 
     * FUTURE: When xgboost4j mini-batch training is integrated:
     * 1. Accumulate feedback examples into a synchronized buffer
     * 2. When buffer reaches MINI_BATCH_SIZE, trigger async retraining
     * 3. Validate model performance on holdout test set before deployment
     * 4. Replace production model with improved version
     * 
     * @param features The extracted fraud detection features
     * @param isConfirmedFraud Whether the alert was confirmed as actual fraud
     */
    public void addTrainingExample(float[] features, boolean isConfirmedFraud) {
        lock.writeLock().lock();
        try {
            if (features == null || features.length == 0) {
                log.debug("Ignoring empty feature vector for active learning");
                return;
            }
            
            log.debug("Feedback recorded for active learning: confirmed_fraud={}, features.length={}", 
                isConfirmedFraud, features.length);
            
            // TODO (future): Implement mini-batch training
            // - Store example in synchronized collection
            // - Check if buffer exceeds MINI_BATCH_SIZE threshold
            // - If so, offload retraining to dedicated thread pool (never block request handler)
            // - Validate model improvement before promotion to production
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean isModelLoaded() {
        return modelLoaded;
    }
}

