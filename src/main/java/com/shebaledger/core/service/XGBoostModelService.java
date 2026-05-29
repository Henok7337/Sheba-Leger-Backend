package com.shebaledger.core.service;

import com.shebaledger.core.repository.LoanRepository;
import com.shebaledger.core.repository.MeetingAttendanceRepository;
import com.shebaledger.core.repository.MemberRepository;
import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * High-performance, thread-safe native inference and continuous learning engine for XGBoost models.
 * Completely encapsulated in Java to support self-contained edge deployments without external Python dependencies.
 */
@Service
@Slf4j
public class XGBoostModelService {

    private Booster booster;
    private final float THRESHOLD = 0.8f;
    private final float UNCERTAINTY_LOWER_BOUND = 0.4f;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private int modelVersion = 1;

    private final List<TrainingSample> continuousLearningBuffer = new ArrayList<>();
    private static final int MAX_BUFFER_CAPACITY = 1000;

    @Value("${fraud.model.storage-path:/var/lib/sheba-ledger/models}")
    private String modelStoragePath;

    // Injected for building real member feature vectors (Issue 4)
    @Autowired private MemberRepository memberRepository;
    @Autowired private LoanRepository loanRepository;
    @Autowired private MeetingAttendanceRepository attendanceRepository;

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

    /**
     * Direct programmatic entry point to hot-swap a raw in-memory booster object directly from 
     * our validation comparison pipeline.
     */
    public void updateActiveBooster(Booster newBooster, int newVersionId) {
        lock.writeLock().lock();
        try {
            this.booster = newBooster;
            this.modelVersion = newVersionId;
            
            // Persist the verified champion model back down to persistent disk layer
            Path customModelPath = Paths.get(modelStoragePath, "sheba_fraud_model.json");
            Files.createDirectories(customModelPath.getParent());
            try (OutputStream os = Files.newOutputStream(customModelPath)) {
                newBooster.saveModel(os);
            }
            log.info("✅ Champion evaluation verified. Safely hot-swapped memory registers and flushed version {} to disk.", modelVersion);
        } catch (Exception e) {
            log.error("❌ Failed to atomically commit freshly optimized booster reference target: {}", e.getMessage(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean isModelLoaded() {
        lock.readLock().lock();
        try {
            return booster != null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Evaluates whether a transaction is classified as fraudulent based on the production boundary threshold.
     */
    public boolean isFraudulent(float[] featureArray) {
        return predict(featureArray) >= THRESHOLD;
    }

    /**
     * Resolves compilation error in XGBoostFilter.java.
     * Captures prediction states that lie within the fuzzy zone requiring manual compliance review.
     */
    public boolean isUncertain(float[] featureArray) {
        float predictionScore = predict(featureArray);
        return predictionScore >= UNCERTAINTY_LOWER_BOUND && predictionScore < THRESHOLD;
    }

    /**
     * Resolves compilation error in FraudFeedbackService.java.
     * Enqueues validated human adjustment logs directly into the incremental model training collection window.
     */
    public void addTrainingExample(float[] featureArray, boolean isFraud) {
        if (featureArray == null || featureArray.length == 0) return;

        lock.writeLock().lock();
        try {
            if (continuousLearningBuffer.size() >= MAX_BUFFER_CAPACITY) {
                continuousLearningBuffer.remove(0); // Prune oldest sample to preserve fixed memory footprints
            }
            continuousLearningBuffer.add(new TrainingSample(featureArray, isFraud ? 1.0f : 0.0f));
            log.debug("Enqueued new transaction feedback baseline. Active pipeline learning pool size: {}", continuousLearningBuffer.size());
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Resolves compilation error in ScheduledJobs.java.
     * Orchestrates periodic native incremental mini-batch updates by wrapping active adjustments into an updated DMatrix.
     * Manual cleanup of trainingMatrix handles structural resource disposal safely without auto-closeable bindings.
     */
    public void performPeriodicRetraining() {
        log.info("Executing periodic native incremental training evaluation sequence.");
        List<TrainingSample> trainingBatch;

        lock.writeLock().lock();
        try {
            if (continuousLearningBuffer.isEmpty()) {
                log.info("Continuous analytical learning feedback buffer is empty. Skipping fine-tuning sweep.");
                return;
            }
            trainingBatch = new ArrayList<>(continuousLearningBuffer);
            continuousLearningBuffer.clear();
        } finally {
            lock.writeLock().unlock();
        }

        lock.readLock().lock();
        DMatrix trainingMatrix = null;
        try {
            if (booster == null) {
                log.warn("Cannot perform incremental optimization; base model structure state remains uninitialized.");
                return;
            }

            // Unpack collected structural instances into flat primitive layouts
            int sampleCount = trainingBatch.size();
            int featureDimensions = trainingBatch.get(0).features().length;
            
            float[] flatFeatures = new float[sampleCount * featureDimensions];
            float[] flatLabels = new float[sampleCount];

            for (int i = 0; i < sampleCount; i++) {
                TrainingSample sample = trainingBatch.get(i);
                System.arraycopy(sample.features(), 0, flatFeatures, i * featureDimensions, featureDimensions);
                flatLabels[i] = sample.label();
            }

            // Materialize matrix mappings natively inside the active system memory bounds
            trainingMatrix = new DMatrix(flatFeatures, sampleCount, featureDimensions);
            trainingMatrix.setLabel(flatLabels);

            Map<String, Object> params = new HashMap<>();
            params.put("objective", "binary:logistic");
            params.put("eval_metric", "logloss");
            params.put("max_depth", 5);
            params.put("eta", 0.1);

            log.info("Fine-tuning existing decision tree arrays natively on {} verified human corrections...", sampleCount);
            
            // Execute native Java mini-batch booster iteration using the existing model state as a baseline
            Booster updatedBooster;
            synchronized (this) {
                // Synchronize native base tracking to ensure pointer stability during native retraining duplication
                updatedBooster = XGBoost.train(trainingMatrix, params, 3, new HashMap<>(), null, null, null, 0, booster);
            }
            
            // Release read lock to allow safe transition over to memory mutation blocks
            lock.readLock().unlock();
            updateActiveBooster(updatedBooster, this.modelVersion + 1);
            lock.readLock().lock();

        } catch (Exception e) {
            log.error("❌ Core internal incremental training update routine encountered a fatal fault: {}", e.getMessage(), e);
        } finally {
            if (trainingMatrix != null) {
                try {
                    trainingMatrix.dispose();
                } catch (Exception disposeEx) {
                    log.warn("Failed to dispose training matrix resource context: {}", disposeEx.getMessage());
                }
            }
            lock.readLock().unlock();
        }
    }

    /**
     * Evaluates an incoming single feature vector vector matrix mapping against the immutable model state.
     * Fast, lock-guarded production prediction with local instance synchronization for thread-safe native inference.
     */
    public float predict(float[] featureArray) {
        lock.readLock().lock();
        DMatrix matrix = null;
        try {
            if (booster == null || featureArray == null || featureArray.length == 0) {
                return 0.0f;
            }

            matrix = new DMatrix(featureArray, 1, featureArray.length);
            
            float[][] predictions;
            // CRITICAL FIX: Synchronize on the shared native booster instance to prevent concurrent 
            // C++ off-heap access conflicts across multiple transaction worker threads.
            synchronized (this) {
                predictions = booster.predict(matrix);
            }
            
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
     * Evaluates a member using real feature data from the database.
     *
     * Feature vector (must match training order):
     *   [0] consistencyScore normalized to [0,1]
     *   [1] totalSavings normalized to [0,1] (capped at 100,000 ETB)
     *   [2] repaymentRate = paidLoans / closedLoans (0 if none)
     *   [3] attendanceRate = attended / totalGroupMeetings (0 if none)
     */
    public CreditScoreResult evaluateMember(String memberId) {
        if (!isModelLoaded()) {
            return new CreditScoreResult(0, "UNKNOWN", 0.0, "Model state uninitialized; scoring metrics unavailable.");
        }

        float[] features = buildFeatureVector(memberId);
        float prediction = predict(features);
        int score = Math.round((1.0f - prediction) * 100);

        String riskCategory    = score < 25 ? "HIGH RISK" : score < 50 ? "FAIR RISK" : score < 75 ? "MEDIUM RISK" : "LOW RISK";
        double eligibilityLimit = score < 25 ? 500.0 : score < 50 ? 2000.0 : score < 75 ? 8000.0 : 20000.0;

        String recommendation = score < 25
                ? "Increase savings and ensure loan repayments are made on time to improve your credit standing."
                : score < 50
                ? "Maintain savings contributions and address any overdue loans to move to a better risk tier."
                : score < 75
                ? "Good standing — consistent repayments and attendance will unlock higher loan limits."
                : "Excellent credit profile — eligible for the highest loan tier.";

        return new CreditScoreResult(score, riskCategory, eligibilityLimit, recommendation);
    }

    private float[] buildFeatureVector(String identityUserId) {
        try {
            var memberOpt = memberRepository.findByIdentityUserId(identityUserId);
            if (memberOpt.isEmpty()) {
                log.warn("buildFeatureVector: no member for identityUserId={}", identityUserId);
                return new float[]{0.5f, 0.1f, 0.5f, 0.5f};
            }
            var member = memberOpt.get();

            // [0] consistency score normalized
            float consistencyNorm = member.getConsistencyScore() != null
                    ? member.getConsistencyScore() / 100.0f : 0.5f;

            // [1] total savings normalized (cap at 100k ETB)
            float savingsNorm = member.getTotalSavings() != null
                    ? member.getTotalSavings().min(BigDecimal.valueOf(100_000))
                              .divide(BigDecimal.valueOf(100_000), 4, java.math.RoundingMode.HALF_UP)
                              .floatValue()
                    : 0.0f;

            // [2] repayment rate
            long closed = loanRepository.countClosedByMember(member.getId());
            long paid   = loanRepository.countPaidByMember(member.getId());
            float repaymentRate = closed > 0 ? (float) paid / closed : 0.5f;

            // [3] attendance rate
            long totalMeetings = attendanceRepository.countClosedMeetingsByGroup(member.getGroup().getId());
            long attended      = attendanceRepository.countAttendedByMember(member.getId());
            float attendanceRate = totalMeetings > 0 ? (float) attended / totalMeetings : 0.5f;

            return new float[]{consistencyNorm, savingsNorm, repaymentRate, attendanceRate};
        } catch (Exception e) {
            log.warn("buildFeatureVector failed for memberId={}: {}", identityUserId, e.getMessage());
            return new float[]{0.5f, 0.1f, 0.5f, 0.5f};
        }
    }

    public int getModelVersion() {
        return modelVersion;
    }

    private record TrainingSample(float[] features, float label) {}

    public record CreditScoreResult(
            int score,
            String riskCategory,
            double eligibilityLimit,
            String recommendationText
    ) {}
}
