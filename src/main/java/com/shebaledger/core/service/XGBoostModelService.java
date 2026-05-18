package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import ml.dmlc.xgboost4j.java.XGBoostError;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Service
@Slf4j
public class XGBoostModelService {

    private static final int MINI_BATCH_SIZE = 50; // Retrain after 50 verified examples
    private static final int MAX_BUFFER_SIZE = 1000; // Don't let buffer grow too large

    private volatile Booster booster;
    private volatile boolean modelLoaded = false;
    private final Object predictionLock = new Object();
    private final float THRESHOLD = 0.8f; // 80% certainty threshold

    // ACTIVE LEARNING: Mini-batch buffer for retraining
    private final BlockingQueue<TrainingExample> learningBuffer = new LinkedBlockingQueue<>(MAX_BUFFER_SIZE);
    private final ExecutorService trainingExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "xgboost-training-worker");
        t.setDaemon(true);
        return t;
    });
    private final Object trainingLock = new Object();
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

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
            this.modelLoaded = true;
            log.info("✅ Sheba Fraud AI Model loaded successfully into Spring Boot 4.0.3");
        } catch (Exception e) {
            this.modelLoaded = false;
            log.error("❌ Critical Error: Could not load XGBoost model. Fraud detection will be degraded. Error: {}", e.getMessage());
        }
    }

    /**
     * ACTIVE LEARNING: Add verified example to learning buffer
     */
    public void addTrainingExample(float[] features, boolean isFraud) {
        if (features == null || features.length == 0) {
            log.debug("Ignoring empty feedback example.");
            return;
        }

        TrainingExample example = new TrainingExample(features, isFraud ? 1.0f : 0.0f);
        synchronized (learningBuffer) {
            if (!learningBuffer.offer(example)) {
                learningBuffer.poll();
                learningBuffer.offer(example);
            }
        }

        log.debug("Added training example to buffer. Buffer size: {}", learningBuffer.size());

        if (learningBuffer.size() >= MINI_BATCH_SIZE) {
            trainingExecutor.execute(this::processTrainingQueue);
        }
    }

    /**
     * MINI-BATCH LEARNING: Retrain model with accumulated examples
     */
    private void processTrainingQueue() {
        if (learningBuffer.isEmpty()) {
            return;
        }
        
        synchronized (trainingLock) {
            List<TrainingExample> examples = new ArrayList<>();
            learningBuffer.drainTo(examples, MINI_BATCH_SIZE);
            if (examples.isEmpty()) {
                return;
            }

            performMiniBatchLearning(examples);
        }
    }

    private void performMiniBatchLearning(List<TrainingExample> examples) {
        lock.writeLock().lock();
        try {
            if (booster == null || examples.isEmpty()) {
                return;
            }

            log.info("Starting mini-batch learning with {} examples", examples.size());

            // BLUE-GREEN SWAP: Create new booster instance for training
            Booster newBooster = null;
            try {
                // Clone the current model as base for incremental learning
                newBooster = XGBoost.loadModel(booster.toByteArray());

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
                DMatrix trainMatrix = null;
                try {
                    trainMatrix = new DMatrix(flattened, examples.size(), cols);
                    trainMatrix.setLabel(labels);

                    // Retrain with new booster instance
                    Map<String, Object> params = Map.of(
                        "objective", "binary:logistic",
                        "max_depth", 6,
                        "eta", 0.1,
                        "subsample", 0.8,
                        "colsample_bytree", 0.8
                    );

                    for (int i = 0; i < 10; i++) { // 10 boosting rounds
                        newBooster.update(trainMatrix, i);
                    }

                    // ATOMIC SWAP: Replace active booster only after training is complete
                    Booster oldBooster = booster;
                    booster = newBooster;
                    newBooster = null; // Prevent disposal

                    // Dispose old booster in background
                    if (oldBooster != null) {
                        trainingExecutor.submit(() -> {
                            try {
                                oldBooster.dispose();
                            } catch (Exception e) {
                                log.warn("Failed to dispose old booster: {}", e.getMessage());
                            }
                        });
                    }

                    // Save new model version
                    saveModelVersion();

                } finally {
                    if (trainMatrix != null) {
                        try {
                            trainMatrix.dispose();
                        } catch (Exception disposeEx) {
                            log.warn("Failed to dispose training DMatrix: {}", disposeEx.getMessage());
                        }
                    }
                }

            } catch (Exception e) {
                log.error("Mini-batch learning failed: {}", e.getMessage());
                // Dispose failed booster
                if (newBooster != null) {
                    try {
                        newBooster.dispose();
                    } catch (Exception disposeEx) {
                        log.warn("Failed to dispose failed booster: {}", disposeEx.getMessage());
                    }
                }
            }

            log.info("Mini-batch learning completed. Model updated to version {}", modelVersion);

        } finally {
            lock.writeLock().unlock();
        }
    }

    @PreDestroy
    public void shutdownTrainingExecutor() {
        trainingExecutor.shutdownNow();
        log.info("XGBoost training executor shutdown complete");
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
            trainingExecutor.execute(() -> {
                synchronized (trainingLock) {
                    List<TrainingExample> examples = new ArrayList<>();
                    learningBuffer.drainTo(examples);
                    if (!examples.isEmpty()) {
                        performMiniBatchLearning(examples);
                    }
                }
            });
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
        return modelLoaded && booster != null;
    }

    public boolean isFraudulent(float[] featureArray) {
        return predict(featureArray) >= THRESHOLD;
    }

    /**
     * Returns fraud probability (0.0 to 1.0) for active learning
     */
    public float predict(float[] featureArray) {
        lock.readLock().lock();
        DMatrix matrix = null;
        try {
            if (featureArray == null || featureArray.length != 7) {
                log.warn("Invalid feature vector length for XGBoost prediction: {}. Using heuristic fallback.",
                        featureArray == null ? 0 : featureArray.length);
                return heuristicFallbackPrediction(featureArray);
            }

            if (booster == null) {
                return heuristicFallbackPrediction(featureArray);
            }

            synchronized (predictionLock) {
                matrix = new DMatrix(featureArray, 1, featureArray.length);
                float[][] predictions = booster.predict(matrix);
                return predictions.length > 0 && predictions[0].length > 0
                        ? predictions[0][0]
                        : heuristicFallbackPrediction(featureArray);
            }
        } catch (Exception e) {
            log.error("AI Prediction failed: {}", e.getMessage(), e);
            return heuristicFallbackPrediction(featureArray);
        } finally {
            if (matrix != null) {
                try {
                    matrix.dispose();
                } catch (Exception disposeEx) {
                    log.warn("Failed to dispose prediction DMatrix: {}", disposeEx.getMessage());
                }
            }
            lock.readLock().unlock();
        }
    }

    private float heuristicFallbackPrediction(float[] featureArray) {
        if (featureArray == null || featureArray.length == 0) {
            return 0.0f;
        }

        float amount = featureArray.length > 1 ? featureArray[1] : 0f;
        float velocityStep = featureArray.length > 0 ? featureArray[0] : 0f;
        float probability = Math.min(1f, (amount / 1_000_000f) + (velocityStep / 10_000f));

        log.warn("XGBoost model unavailable or prediction error encountered; using heuristic fallback probability={}", probability);
        return probability;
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
