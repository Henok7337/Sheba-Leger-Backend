package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * High-performance, thread-safe static inference engine for XGBoost models.
 * Dedicates all training loops exclusively to Python to maintain stability and performance on the Java core.
 */
@Service
public class XGBoostModelService {

    private static final Logger log = LoggerFactory.getLogger(XGBoostModelService.class);

    private static final int MINI_BATCH_SIZE = 50; // Retrain after 50 verified examples
    private static final int MAX_BUFFER_SIZE = 1000; // Don't let buffer grow too large

    private volatile Booster booster;
    private volatile boolean modelLoaded = false;
    private final Object predictionLock = new Object();
    private final float THRESHOLD = 0.8f; // 80% certainty threshold
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private int modelVersion = 1;

    // Infrastructure state declarations
    private final LinkedBlockingQueue<TrainingExample> learningBuffer = new LinkedBlockingQueue<>(MAX_BUFFER_SIZE);
    private final ExecutorService trainingExecutor = Executors.newSingleThreadExecutor();
    private final List<TrainingExample> examples = new ArrayList<>();

    @Value("${fraud.model.storage-path:/var/lib/sheba-ledger/models}")
    private String modelStoragePath;

    public static class TrainingExample {
        public final float[] features;
        public final float label;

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

    private void processTrainingQueue() {
        synchronized (learningBuffer) {
            if (learningBuffer.size() >= MINI_BATCH_SIZE) {
                examples.clear();
                learningBuffer.drainTo(examples, MINI_BATCH_SIZE);
                loadModelArtifact();
            }
        }
    }

    private void saveModelVersion() {
        try {
            Path customModelPath = Paths.get(modelStoragePath, "sheba_fraud_model.json");
            Files.createDirectories(customModelPath.getParent());
            if (booster != null) {
                booster.saveModel(customModelPath.toString());
                log.info("Saved updated model to local path: {}", customModelPath);
            }
        } catch (Exception e) {
            log.error("Failed to save updated model version: {}", e.getMessage());
        }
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
                        final Booster boosterToDispose = oldBooster;
                        trainingExecutor.submit(() -> {
                            try {
                                boosterToDispose.dispose();
                            } catch (Exception disposeEx) {
                                log.warn("Failed to dispose old booster: {}", disposeEx.getMessage());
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

            } catch (Exception innerEx) {
                log.error("Mini-batch learning failed: {}", innerEx.getMessage());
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

    /**
     * Hot-reloads the internal model without dropping existing connections or stopping the server.
     */
    public void reloadModelArtifact(int newVersionId) {
        log.info("Hot-swap trigger received. Overwriting existing model with production version reference: {}", newVersionId);
        this.modelVersion = newVersionId;
        loadModelArtifact();
    }

    public boolean isModelLoaded() {
        return modelLoaded && booster != null;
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
                    log.warn("Failed to dispose calculation matrix resource context: {}", disposeEx.getMessage());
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
     * Formulates localized credit scoring and eligibility indicators from standard risk evaluations.
     */
    public CreditScoreResult evaluateMember(String memberId) {
        if (!isModelLoaded()) {
            return new CreditScoreResult(0, "UNKNOWN", 0.0, "Model state uninitialized; scoring metrics unavailable.");
        }

        // Feature placeholder mapping for evaluation
        float[] sampleFeatures = new float[] {0.1f, 0.2f, 0.3f, 0.4f, 0.5f, 0.6f, 0.7f};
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
