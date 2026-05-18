package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * High-performance, thread-safe static inference engine for XGBoost models.
 * Dedicates all training loops exclusively to Python to maintain stability and performance on the Java core.
 */
@Service
@Slf4j
public class XGBoostModelService {

    private Booster booster;
    private final float THRESHOLD = 0.8f; // 80% certainty threshold
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private int modelVersion = 1;

    @Value("${fraud.model.storage-path:/var/lib/sheba-ledger/models}")
    private String modelStoragePath;

    @PostConstruct
    public void init() {
        loadModelArtifact();
    }

    /**
     * Loads the pre-compiled XGBoost model JSON artifact from local file paths 
     * or the default application classpath resources.
     */
    public void loadModelArtifact() {
        lock.writeLock().lock();
        try {
            Path customModelPath = Paths.get(modelStoragePath, "sheba_fraud_model.json");
            
            if (Files.exists(customModelPath)) {
                log.info("Loading externalized production AI model from path: {}", customModelPath);
                try (InputStream is = Files.newInputStream(customModelPath)) {
                    this.booster = XGBoost.loadModel(is);
                }
            } else {
                log.info("Externalized model path not found. Falling back to default bundle resource artifact.");
                try (InputStream is = new ClassPathResource("models/sheba_fraud_model.json").getInputStream()) {
                    this.booster = XGBoost.loadModel(is);
                }
            }
            log.info("✅ Sheba Fraud AI Inference Model version {} loaded into Core runtime environment.", modelVersion);
        } catch (Exception e) {
            log.error("❌ Critical Error: Could not load XGBoost model artifact. Inference operations are compromised. Error: {}", e.getMessage());
            this.booster = null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Hot-reloads the internal model without dropping existing connections or stopping the server.
     */
    public void reloadModelArtifact(int newVersionId) {
        log.info("Hot-swap trigger received. Overwriting existing model with production version reference: {}", newVersionId);
        this.modelVersion = newVersionId;
        loadModelArtifact();
    }

    public boolean isModelLoaded() {
        lock.readLock().lock();
        try {
            return booster != null;
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean isFraudulent(float[] featureArray) {
        return predict(featureArray) >= THRESHOLD;
    }

    /**
     * Evaluates an incoming single feature vector vector matrix mapping against the immutable model state.
     * Fast, lock-guarded O(1) production prediction.
     */
    public float predict(float[] featureArray) {
        lock.readLock().lock();
        DMatrix matrix = null;
        try {
            if (booster == null || featureArray == null || featureArray.length == 0) {
                return 0.0f;
            }

            matrix = new DMatrix(featureArray, 1, featureArray.length);
            float[][] predictions = booster.predict(matrix);
            return predictions.length > 0 && predictions[0].length > 0 ? predictions[0][0] : 0.0f;
        } catch (Exception e) {
            log.error("AI Prediction inference processing failed: {}", e.getMessage(), e);
            return 0.0f;
        } finally {
            if (matrix != null) {
                try {
                    matrix.dispose();
                } catch (Exception disposeEx) {
                    log.warn("Failed to dispose calculation matrix resource context: {}", disposeEx.getMessage());
                }
            }
            lock.readLock().unlock();
        }
    }

    /**
     * Formulates localized credit scoring and eligibility indicators from standard risk evaluations.
     */
    public CreditScoreResult evaluateMember(String memberId) {
        if (!isModelLoaded()) {
            return new CreditScoreResult(0, "UNKNOWN", 0.0, "Model state uninitialized; scoring metrics unavailable.");
        }

        // Feature placeholder mapping for evaluation
        float[] sampleFeatures = new float[] {0.1f, 0.2f, 0.3f, 0.4f};
        float prediction = predict(sampleFeatures);
        int score = Math.round((1.0f - prediction) * 100); // Invert risk score to match financial health scale
        
        String riskCategory = score < 40 ? "HIGH RISK" : score < 70 ? "MEDIUM RISK" : "LOW RISK";
        double eligibilityLimit = score < 40 ? 1000.0 : score < 70 ? 5000.0 : 15000.0;
        
        String recommendation = score < 40
                ? "Increase savings balances and reduce loan drawdowns to improve ledger credit score indicators."
                : score < 70
                ? "Maintain consistent, timely loan performance repayments and ensure steady savings logs."
                : "Your credit status profile is exceptional; eligible for extended tier loan limits.";

        return new CreditScoreResult(score, riskCategory, eligibilityLimit, recommendation);
    }

    public int getModelVersion() {
        return modelVersion;
    }

    // ----- Active learning / training stubs (no-op placeholders) -----
    public void addTrainingExample(float[] features, boolean label) {
        // Placeholder: buffer the feature/label pair to a training queue or persist for offline retraining.
        log.debug("Received training example (len={}) label={}", features == null ? 0 : features.length, label);
    }

    public boolean isUncertain(float[] features) {
        // Consider predictions near 0.5 as uncertain (simple heuristic)
        float p = predict(features);
        return p > 0.4f && p < 0.6f;
    }

    public void performPeriodicRetraining() {
        // No-op in-core retraining; in production this should trigger an external training pipeline.
        log.info("Periodic retraining requested — currently a no-op placeholder in XGBoostModelService.");
    }

    public record CreditScoreResult(
            int score,
            String riskCategory,
            double eligibilityLimit,
            String recommendationText
    ) {}
}
