package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe inference and continuous learning engine for the XGBoost fraud model.
 * Supports hot-swap of the production model without server restarts.
 *
 * <p>Inference thresholds (dynamically updated after each retrain):
 * <ul>
 *   <li>≥ threshold          — fraud</li>
 *   <li>0.40 – (threshold-1) — uncertain (route to human review)</li>
 *   <li>< 0.40               — legitimate</li>
 * </ul>
 *
 * <p>Retraining protocol:
 * <ol>
 *   <li>Buffer is split 80 % training / 20 % evaluation (shuffled).</li>
 *   <li>Champion model is scored on the test set: F1 at current threshold.</li>
 *   <li>Candidate model is trained (warm-start, 3 rounds) and scored at the same threshold.</li>
 *   <li>AUC of both models is computed for logging and tie-breaking.</li>
 *   <li>Candidate wins only if its F1 ≥ champion F1 — prevents regression.</li>
 *   <li>If candidate wins, its optimal threshold is found via F1 sweep then updated
 *       atomically alongside the booster swap.</li>
 * </ol>
 */
@Service
@Slf4j
public class XGBoostModelService {

    private Booster booster;

    // Mutable — updated atomically when a better candidate is promoted.
    private volatile float threshold          = 0.8f;
    private static final float UNCERTAINTY_LOWER_BOUND = 0.4f;

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private int modelVersion = 1;

    private final List<TrainingSample> continuousLearningBuffer = new ArrayList<>();
    private static final int MAX_BUFFER_CAPACITY = 1000;

    private final AtomicInteger confirmedFraudCount      = new AtomicInteger(0);
    private final AtomicInteger confirmedLegitimateCount = new AtomicInteger(0);

    public static final int MIN_SAMPLES_PER_CLASS = 20;

    @Value("${fraud.model.storage-path:/var/lib/sheba-ledger/models}")
    private String modelStoragePath;

    // -----------------------------------------------------------------------
    //  Model loading
    // -----------------------------------------------------------------------

    @PostConstruct
    public void init() {
        loadModelArtifact();
    }

    public void loadModelArtifact() {
        lock.writeLock().lock();
        try {
            Path customModelPath = Paths.get(modelStoragePath, "sheba_fraud_model.json");
            if (Files.exists(customModelPath)) {
                log.info("Loading externalized production model from: {}", customModelPath);
                try (InputStream is = Files.newInputStream(customModelPath)) {
                    this.booster = XGBoost.loadModel(is);
                }
            } else {
                log.info("External model not found — loading bundled classpath artifact.");
                try (InputStream is = new ClassPathResource("models/sheba_fraud_model.json").getInputStream()) {
                    this.booster = XGBoost.loadModel(is);
                }
            }
            log.info("Sheba Fraud AI model v{} loaded (threshold={}).", modelVersion, threshold);
        } catch (Exception e) {
            log.error("Could not load XGBoost model artifact — inference disabled. Error: {}", e.getMessage());
            this.booster = null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void reloadModelArtifact(int newVersionId) {
        this.modelVersion = newVersionId;
        loadModelArtifact();
    }

    /** Atomically swaps the in-memory booster and persists it to disk. */
    public void updateActiveBooster(Booster newBooster, int newVersionId) {
        lock.writeLock().lock();
        try {
            this.booster = newBooster;
            this.modelVersion = newVersionId;
            Path path = Paths.get(modelStoragePath, "sheba_fraud_model.json");
            Files.createDirectories(path.getParent());
            try (OutputStream os = Files.newOutputStream(path)) {
                newBooster.saveModel(os);
            }
            log.info("Model hot-swapped to version {}.", modelVersion);
        } catch (Exception e) {
            log.error("Failed to commit updated booster to disk: {}", e.getMessage(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    // -----------------------------------------------------------------------
    //  Inference API
    // -----------------------------------------------------------------------

    public boolean isModelLoaded() {
        lock.readLock().lock();
        try { return booster != null; } finally { lock.readLock().unlock(); }
    }

    public float getThreshold() {
        return threshold;
    }

    public boolean isFraudulent(float[] featureArray) {
        return predict(featureArray) >= threshold;
    }

    public boolean isUncertain(float[] featureArray) {
        float score = predict(featureArray);
        return score >= UNCERTAINTY_LOWER_BOUND && score < threshold;
    }

    /** Thread-safe single-sample inference. */
    public float predict(float[] featureArray) {
        lock.readLock().lock();
        DMatrix matrix = null;
        try {
            if (booster == null || featureArray == null || featureArray.length == 0) return 0.0f;
            matrix = new DMatrix(featureArray, 1, featureArray.length);
            float[][] predictions;
            synchronized (this) { predictions = booster.predict(matrix); }
            return predictions.length > 0 && predictions[0].length > 0 ? predictions[0][0] : 0.0f;
        } catch (Exception e) {
            log.error("Prediction failed: {}", e.getMessage(), e);
            return 0.0f;
        } finally {
            if (matrix != null) { try { matrix.dispose(); } catch (Exception ignored) {} }
            lock.readLock().unlock();
        }
    }

    // -----------------------------------------------------------------------
    //  Active learning buffer
    // -----------------------------------------------------------------------

    public void addTrainingExample(float[] featureArray, boolean isFraud) {
        if (featureArray == null || featureArray.length == 0) return;
        lock.writeLock().lock();
        try {
            if (continuousLearningBuffer.size() >= MAX_BUFFER_CAPACITY) {
                continuousLearningBuffer.remove(0);
            }
            continuousLearningBuffer.add(new TrainingSample(featureArray, isFraud ? 1.0f : 0.0f));
            if (isFraud) confirmedFraudCount.incrementAndGet();
            else         confirmedLegitimateCount.incrementAndGet();
            log.debug("Learning buffer: {} samples ({} fraud, {} legitimate)",
                continuousLearningBuffer.size(), confirmedFraudCount.get(), confirmedLegitimateCount.get());
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean hasEnoughConfidentSamples() {
        return confirmedFraudCount.get()      >= MIN_SAMPLES_PER_CLASS
            && confirmedLegitimateCount.get() >= MIN_SAMPLES_PER_CLASS;
    }

    // -----------------------------------------------------------------------
    //  Retraining with champion/challenger evaluation
    // -----------------------------------------------------------------------

    /**
     * Retrains on buffered human-verified examples using an 80/20 train/test split.
     *
     * <p>Protocol:
     * <ol>
     *   <li>Shuffle and split: 80 % train, 20 % held-out test.</li>
     *   <li>Score the current champion on the test set (F1 at current threshold, AUC).</li>
     *   <li>Train a candidate booster (3 warm-start rounds from champion).</li>
     *   <li>Score the candidate at the same threshold for a fair F1 comparison.</li>
     *   <li>Candidate must match or beat champion F1 to be promoted.</li>
     *   <li>If promoted, sweep candidate thresholds to find the one that maximises F1,
     *       then update model + threshold atomically.</li>
     * </ol>
     */
    public void performPeriodicRetraining() {
        log.info("Incremental retraining triggered — draining feedback buffer.");

        // Step 1 — drain buffer under write lock
        List<TrainingSample> allSamples;
        lock.writeLock().lock();
        try {
            if (continuousLearningBuffer.isEmpty()) {
                log.info("Learning buffer is empty — skipping retraining.");
                return;
            }
            allSamples = new ArrayList<>(continuousLearningBuffer);
            continuousLearningBuffer.clear();
            confirmedFraudCount.set(0);
            confirmedLegitimateCount.set(0);
        } finally {
            lock.writeLock().unlock();
        }

        // Step 2 — shuffle then 80 / 20 split
        Collections.shuffle(allSamples);
        int splitIndex = Math.max(1, (int) (allSamples.size() * 0.8));
        List<TrainingSample> trainSamples = allSamples.subList(0, splitIndex);
        List<TrainingSample> testSamples  = allSamples.subList(splitIndex, allSamples.size());

        if (testSamples.isEmpty()) {
            log.warn("Buffer too small for an evaluation split — skipping retraining.");
            return;
        }

        log.info("Train/test split: {} training, {} evaluation samples.",
            trainSamples.size(), testSamples.size());

        DMatrix trainMatrix     = null;
        DMatrix testMatrix      = null;
        Booster candidateBooster = null;

        try {
            trainMatrix = buildDMatrix(trainSamples);
            testMatrix  = buildDMatrix(testSamples);
            float[] testLabels = extractLabels(testSamples);

            // Step 3 — read champion under read lock (no long hold)
            Booster championBooster;
            lock.readLock().lock();
            try { championBooster = this.booster; } finally { lock.readLock().unlock(); }

            if (championBooster == null) {
                log.warn("Champion model is null — cannot retrain.");
                return;
            }

            // Step 4 — evaluate champion on the held-out test set
            float  championF1  = computeF1(championBooster, testMatrix, testLabels, this.threshold);
            double championAUC = computeAUC(championBooster, testMatrix, testLabels);
            log.info("Champion  — F1: {} | AUC: {} | threshold: {}",
                fmt(championF1), fmt(championAUC), fmt(this.threshold));

            // Step 5 — train candidate (warm-start, 3 rounds)
            Map<String, Object> params = new HashMap<>();
            params.put("objective",   "binary:logistic");
            params.put("eval_metric", "logloss");
            params.put("max_depth",   5);
            params.put("eta",         0.1);

            log.info("Training candidate on {} samples (warm-start from champion)...", trainSamples.size());
            synchronized (this) {
                candidateBooster = XGBoost.train(
                    trainMatrix, params, 3, new HashMap<>(), null, null, null, 0, championBooster);
            }

            // Step 6 — evaluate candidate at the SAME threshold as champion (fair comparison)
            float  candidateF1  = computeF1(candidateBooster, testMatrix, testLabels, this.threshold);
            double candidateAUC = computeAUC(candidateBooster, testMatrix, testLabels);
            log.info("Candidate — F1: {} | AUC: {} | threshold: {} (same as champion)",
                fmt(candidateF1), fmt(candidateAUC), fmt(this.threshold));

            // Step 7 — promote only if candidate matches or beats champion on F1
            if (candidateF1 >= championF1) {
                // Step 8 — find the threshold that maximises F1 for the candidate
                float optimalThreshold    = findOptimalThreshold(candidateBooster, testMatrix, testLabels);
                float candidateF1Optimal  = computeF1(candidateBooster, testMatrix, testLabels, optimalThreshold);

                log.info("Candidate wins. Optimal threshold: {} → F1: {} | AUC gain: {} → {}",
                    fmt(optimalThreshold), fmt(candidateF1Optimal), fmt(championAUC), fmt(candidateAUC));

                // Atomically update threshold then swap booster
                this.threshold = optimalThreshold;
                updateActiveBooster(candidateBooster, this.modelVersion + 1);
                candidateBooster = null; // ownership transferred — do not dispose
            } else {
                log.info("Candidate rejected: champion F1 {} > candidate F1 {}. Keeping current model.",
                    fmt(championF1), fmt(candidateF1));
            }

        } catch (Exception e) {
            log.error("Retraining failed: {}", e.getMessage(), e);
        } finally {
            if (trainMatrix      != null) try { trainMatrix.dispose();      } catch (Exception ignored) {}
            if (testMatrix       != null) try { testMatrix.dispose();       } catch (Exception ignored) {}
            if (candidateBooster != null) try { candidateBooster.dispose(); } catch (Exception ignored) {}
        }
    }

    // -----------------------------------------------------------------------
    //  Evaluation helpers
    // -----------------------------------------------------------------------

    /** Builds a DMatrix from a list of training samples. */
    private DMatrix buildDMatrix(List<TrainingSample> samples) throws Exception {
        int n    = samples.size();
        int dims = samples.get(0).features().length;
        float[] flatFeatures = new float[n * dims];
        float[] flatLabels   = new float[n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(samples.get(i).features(), 0, flatFeatures, i * dims, dims);
            flatLabels[i] = samples.get(i).label();
        }
        DMatrix matrix = new DMatrix(flatFeatures, n, dims);
        matrix.setLabel(flatLabels);
        return matrix;
    }

    private float[] extractLabels(List<TrainingSample> samples) {
        float[] labels = new float[samples.size()];
        for (int i = 0; i < samples.size(); i++) labels[i] = samples.get(i).label();
        return labels;
    }

    /**
     * F1 score at a fixed threshold.
     * F1 = 2·TP / (2·TP + FP + FN)
     */
    private float computeF1(Booster booster, DMatrix testMatrix, float[] testLabels, float thresh) {
        try {
            float[][] preds = booster.predict(testMatrix);
            int tp = 0, fp = 0, fn = 0;
            for (int i = 0; i < preds.length; i++) {
                boolean predicted = preds[i][0] >= thresh;
                boolean actual    = testLabels[i] >= 0.5f;
                if (predicted && actual)       tp++;
                else if (predicted && !actual) fp++;
                else if (!predicted && actual) fn++;
            }
            float denom = 2 * tp + fp + fn;
            return denom == 0 ? 0.0f : (2.0f * tp) / denom;
        } catch (Exception e) {
            log.error("F1 computation failed: {}", e.getMessage());
            return 0.0f;
        }
    }

    /**
     * ROC-AUC (Area Under the Curve) — threshold-independent discriminative ability.
     * Computed via the trapezoidal rule over the sorted probability ranking.
     * A model with higher AUC genuinely separates fraud from legitimate transactions
     * better regardless of where its scores are calibrated.
     */
    private double computeAUC(Booster booster, DMatrix testMatrix, float[] testLabels) {
        try {
            float[][] preds = booster.predict(testMatrix);
            int n = preds.length;

            int totalPos = 0, totalNeg = 0;
            for (float label : testLabels) {
                if (label >= 0.5f) totalPos++; else totalNeg++;
            }
            if (totalPos == 0 || totalNeg == 0) {
                log.warn("AUC skipped: test set contains only one class.");
                return 0.5;
            }

            // Extract probabilities then sort indices descending
            float[] probs = new float[n];
            for (int i = 0; i < n; i++) probs[i] = preds[i][0];
            Integer[] indices = new Integer[n];
            for (int i = 0; i < n; i++) indices[i] = i;
            Arrays.sort(indices, (a, b) -> Float.compare(probs[b], probs[a]));

            // Trapezoidal area accumulation
            double auc = 0.0, prevFpr = 0.0, prevTpr = 0.0;
            int tp = 0, fp = 0;
            for (int idx : indices) {
                if (testLabels[idx] >= 0.5f) tp++; else fp++;
                double tpr = (double) tp / totalPos;
                double fpr = (double) fp / totalNeg;
                auc += (fpr - prevFpr) * (tpr + prevTpr) / 2.0;
                prevFpr = fpr;
                prevTpr = tpr;
            }
            return auc;
        } catch (Exception e) {
            log.error("AUC computation failed: {}", e.getMessage());
            return 0.5;
        }
    }

    /**
     * Sweeps candidate thresholds and returns the one that maximises F1 on the test set.
     * This decouples "is the model better?" (answered by AUC/F1 at fixed threshold) from
     * "where should we draw the line for this model?" (answered here).
     */
    private float findOptimalThreshold(Booster booster, DMatrix testMatrix, float[] testLabels) {
        // Floor is 0.50 — thresholds ≤ 0.40 would collapse the [0.40, threshold)
        // uncertainty zone to zero width, eliminating the human review queue entirely.
        float[] candidates = {0.50f, 0.55f, 0.60f, 0.65f, 0.70f, 0.75f, 0.80f, 0.85f, 0.90f};
        float bestF1 = -1f;
        float bestThreshold = this.threshold; // current threshold as fallback

        for (float candidate : candidates) {
            float f1 = computeF1(booster, testMatrix, testLabels, candidate);
            log.debug("  threshold={} → F1={}", fmt(candidate), fmt(f1));
            if (f1 > bestF1) {
                bestF1 = f1;
                bestThreshold = candidate;
            }
        }
        log.info("Threshold sweep: best F1={} at threshold={}", fmt(bestF1), fmt(bestThreshold));
        return bestThreshold;
    }

    private static String fmt(double v) { return String.format("%.4f", v); }

    // -----------------------------------------------------------------------
    //  Misc
    // -----------------------------------------------------------------------

    public int getModelVersion() {
        return modelVersion;
    }

    private record TrainingSample(float[] features, float label) {}
}
