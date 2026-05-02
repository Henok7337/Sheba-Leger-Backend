package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import ml.dmlc.xgboost4j.java.XGBoostError;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

@Service
@Slf4j
public class XGBoostModelService {

    private Booster booster;
    private final float THRESHOLD = 0.8f; // 80% certainty threshold

    // ACTIVE LEARNING: Mini-batch buffer for retraining
    private final ConcurrentLinkedQueue<TrainingExample> learningBuffer = new ConcurrentLinkedQueue<>();
    private final int MINI_BATCH_SIZE = 50; // Retrain after 50 verified examples
    private final int MAX_BUFFER_SIZE = 1000; // Don't let buffer grow too large

    // Model versioning for rollback
    private int modelVersion = 1;

    // Externalized model storage path for production deployment
    @Value("${fraud.model.storage-path:/var/lib/sheba-ledger/models}")
    private String modelStoragePath;

    // Query-based learning: Uncertainty threshold
    private final float UNCERTAINTY_THRESHOLD = 0.4f; // Predictions between 0.4-0.6 are "uncertain"

    /**
     * Data class for training examples collected from human feedback
     */
    public static class TrainingExample {
        public final float[] features;
        public final float label; // 1.0 = fraud, 0.0 = legitimate

        public TrainingExample(float[] features, float label) {
            this.features = features;
            this.label = label;
        }
    }

    @PostConstruct
    public void init() {
        try {
            // Loading the model from the directory we just discussed
            InputStream is = new ClassPathResource("models/sheba_fraud_model.json").getInputStream();
            this.booster = XGBoost.loadModel(is);
            log.info("✅ Sheba Fraud AI Model loaded successfully into Spring Boot 4.0.3");
        } catch (Exception e) {
            log.error("❌ Critical Error: Could not load XGBoost model. Fraud detection will be degraded. Error: {}", e.getMessage());
        }
    }

    /**
     * ACTIVE LEARNING: Add verified example to learning buffer
     */
    public void addTrainingExample(float[] features, boolean isFraud) {
        if (learningBuffer.size() >= MAX_BUFFER_SIZE) {
            // Remove oldest example to prevent unbounded growth
            learningBuffer.poll();
        }

        learningBuffer.add(new TrainingExample(features, isFraud ? 1.0f : 0.0f));
        log.debug("Added training example to buffer. Buffer size: {}", learningBuffer.size());

        // Trigger mini-batch learning if buffer is full
        if (learningBuffer.size() >= MINI_BATCH_SIZE) {
            performMiniBatchLearning();
        }
    }

    /**
     * MINI-BATCH LEARNING: Retrain model with accumulated examples
     */
    private void performMiniBatchLearning() {
        if (learningBuffer.isEmpty()) {
            return;
        }

        try {
            log.info("Starting mini-batch learning with {} examples", learningBuffer.size());

            // Convert buffer to training data
            List<TrainingExample> examples = new ArrayList<>(learningBuffer);
            float[][] features = new float[examples.size()][];
            float[] labels = new float[examples.size()];

            for (int i = 0; i < examples.size(); i++) {
                features[i] = examples.get(i).features;
                labels[i] = examples.get(i).label;
            }

            // Flatten the feature matrix into a single vector for DMatrix
            int cols = features[0].length;
            float[] flattened = new float[examples.size() * cols];
            for (int i = 0; i < examples.size(); i++) {
                System.arraycopy(features[i], 0, flattened, i * cols, cols);
            }

            // Create training matrix
            DMatrix trainMatrix = new DMatrix(flattened, examples.size(), cols);
            trainMatrix.setLabel(labels);

            // Retrain with existing model as base (incremental learning)
            Map<String, Object> params = Map.of(
                "objective", "binary:logistic",
                "max_depth", 6,
                "eta", 0.1,
                "subsample", 0.8,
                "colsample_bytree", 0.8
            );

            // Perform incremental training (continue from current model)
            Map<String, DMatrix> watches = Map.of("train", trainMatrix);
            for (int i = 0; i < 10; i++) { // 10 boosting rounds
                booster.update(trainMatrix, i);
            }

            // Save new model version
            saveModelVersion();

            // Clear buffer after successful learning
            learningBuffer.clear();

            log.info("Mini-batch learning completed. Model updated to version {}", modelVersion);

        } catch (Exception e) {
            log.error("Mini-batch learning failed: {}", e.getMessage());
        }
    }

    /**
     * Save model with versioning for rollback capability
     */
    private void saveModelVersion() {
        try {
            modelVersion++;
            Path modelDir = Paths.get(modelStoragePath);
            Files.createDirectories(modelDir);
            
            String versionedPath = modelDir.resolve("sheba_fraud_model_v" + modelVersion + ".json").toString();

            try (FileOutputStream fos = new FileOutputStream(versionedPath)) {
                booster.saveModel(fos);
            }

            log.info("Model version {} saved to {}", modelVersion, versionedPath);

        } catch (Exception e) {
            log.error("Failed to save model version: {}", e.getMessage());
        }
    }

    /**
     * PERIODIC LEARNING: Force retraining (call this from scheduler)
     */
    public void performPeriodicRetraining() {
        if (!learningBuffer.isEmpty()) {
            log.info("Performing periodic retraining with {} buffered examples", learningBuffer.size());
            performMiniBatchLearning();
        }
    }

    /**
     * Get current buffer size for monitoring
     */
    public int getBufferSize() {
        return learningBuffer.size();
    }

    /**
     * Get current model version
     */
    public int getModelVersion() {
        return modelVersion;
    }

    public boolean isModelLoaded() {
        return booster != null;
    }

    public boolean isFraudulent(float[] featureArray) {
        return predict(featureArray) >= THRESHOLD;
    }

    /**
     * Returns fraud probability (0.0 to 1.0) for active learning
     */
    public float predict(float[] featureArray) {
        if (booster == null) return 0.0f;

        try {
            DMatrix matrix = new DMatrix(featureArray, 1, featureArray.length);
            float[][] predictions = booster.predict(matrix);
            return predictions[0][0];
        } catch (Exception e) {
            log.error("AI Prediction failed: {}", e.getMessage());
            return 0.0f;
        }
    }

    /**
     * ACTIVE LEARNING: Check if prediction is uncertain (should be prioritized for human review)
     */
    public CreditScoreResult evaluateMember(String memberId) {
        if (!isModelLoaded()) {
            return new CreditScoreResult(0, "UNKNOWN", 0.0, "Model not loaded; no credit data available.");
        }

        // Placeholder: In production, map member features and predictions to member-specific scores
        float[] sampleFeatures = new float[] {0.1f, 0.2f, 0.3f, 0.4f};
        float prediction = predict(sampleFeatures);
        int score = Math.round(prediction * 100);
        String riskCategory = score < 40 ? "HIGH RISK" : score < 70 ? "MEDIUM RISK" : "LOW RISK";
        double eligibilityLimit = score < 40 ? 1000.0 : score < 70 ? 5000.0 : 15000.0;
        String recommendation = score < 40
                ? "Increase savings and reduce loan usage to improve your score."
                : score < 70
                ? "Maintain timely repayments and save regularly."
                : "Your credit profile is healthy; consider applying for a loan if needed.";

        return new CreditScoreResult(score, riskCategory, eligibilityLimit, recommendation);
    }

    public record CreditScoreResult(
            int score,
            String riskCategory,
            double eligibilityLimit,
            String recommendationText
    ) {}

    public boolean isUncertain(float[] featureArray) {
        float probability = predict(featureArray);
        return probability >= UNCERTAINTY_THRESHOLD && probability <= (1.0f - UNCERTAINTY_THRESHOLD);
    }
}
