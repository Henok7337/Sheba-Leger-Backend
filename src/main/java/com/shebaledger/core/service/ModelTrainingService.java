package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Core analytical training orchestration engine for the internal Java ML lifecycle.
 * Implements full Champion-Challenger validation splits and performance matrices.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelTrainingService {

    private final XGBoostModelService modelService;

    /**
     * Executes a native baseline training run over structural transaction arrays.
     * Evaluates a holdout dataset to calculate cross-entropy logloss performance.
     *
     * @param historicDataset Raw historical records packed into primitive training rows.
     * @param labels           The expected categorical target assignments.
     * @param totalFeatures    The feature length dimension of each data row.
     */
    public void trainAndEvaluateNewChampion(List<float[]> historicDataset, List<Float> labels, int totalFeatures) {
        if (historicDataset == null || historicDataset.isEmpty() || historicDataset.size() != labels.size()) {
            log.warn("Training canceled: Input datasets are empty or structural lengths do not match.");
            return;
        }

        int totalInstances = historicDataset.size();
        log.info("Initializing full Java ML training pipeline over {} structural ledger instances.", totalInstances);

        // 1. Establish an 80% Train vs 20% Evaluation validation split boundary
        int trainCount = (int) (totalInstances * 0.8);
        int evalCount = totalInstances - trainCount;

        if (trainCount == 0 || evalCount == 0) {
            log.warn("Dataset volume insufficient to construct validation holdout matrices.");
            return;
        }

        float[] trainFeatures = new float[trainCount * totalFeatures];
        float[] trainLabels = new float[trainCount];
        float[] evalFeatures = new float[evalCount * totalFeatures];
        float[] evalLabels = new float[evalCount];

        // Flatten multidimensional lists into continuous primitive buffers for JVM native interaction
        for (int i = 0; i < trainCount; i++) {
            System.arraycopy(historicDataset.get(i), 0, trainFeatures, i * totalFeatures, totalFeatures);
            trainLabels[i] = labels.get(i);
        }
        for (int i = 0; i < evalCount; i++) {
            System.arraycopy(historicDataset.get(trainCount + i), 0, evalFeatures, i * totalFeatures, totalFeatures);
            evalLabels[i] = labels.get(trainCount + i);
        }

        DMatrix trainMatrix = null;
        DMatrix evalMatrix = null;
        Booster challengerBooster = null;

        try {
            trainMatrix = new DMatrix(trainFeatures, trainCount, totalFeatures);
            trainMatrix.setLabel(trainLabels);

            evalMatrix = new DMatrix(evalFeatures, evalCount, totalFeatures);
            evalMatrix.setLabel(evalLabels);

            // Configure booster model criteria configurations
            Map<String, Object> params = new HashMap<>();
            params.put("objective", "binary:logistic");
            params.put("eval_metric", "logloss");
            params.put("max_depth", 6);
            params.put("eta", 0.3);
            params.put("verbosity", 1);

            Map<String, DMatrix> watches = new HashMap<>();
            watches.put("train", trainMatrix);
            watches.put("eval", evalMatrix);

            log.info("Spawning structural challenger ensemble trees natively via XGBoost4J runtime...");
            challengerBooster = XGBoost.train(trainMatrix, params, 10, watches, null, null, null, 0, null);

            // 2. Performance Metric Comparison Loop (Champion vs Challenger Matrix)
            float challengerLoss = calculateMatrixLogLoss(challengerBooster, evalMatrix, evalLabels);
            log.info("Challenger holdout validation evaluation completed. Calculated LogLoss: {}", challengerLoss);

            boolean isSafeToSwap = true;
            if (modelService.isModelLoaded()) {
                // Evaluate the current champion on the same eval features (not zero-vectors)
                float championLoss = calculateCurrentChampionLoss(evalFeatures, totalFeatures, evalLabels);
                log.info("Active Champion baseline holdout metric score: {}", championLoss);

                // Ensure the challenger's cross-entropy loss does not degrade past performance limits
                if (challengerLoss > championLoss * 1.05f) {
                    log.warn("❌ Challenger failed validation gates. Model degradation detected. Aborting automated swap.");
                    isSafeToSwap = false;
                }
            }

            if (isSafeToSwap) {
                int nextVersion = modelService.getModelVersion() + 1;
                log.info("🏆 Challenger verified as superior or stable. Executing hot-swap assignment.");
                modelService.updateActiveBooster(challengerBooster, nextVersion);
            }

        } catch (Exception e) {
            log.error("❌ Native training execution loop threw an unhandled execution fault: {}", e.getMessage(), e);
        } finally {
            // Clean up off-heap memory footprints explicitly to eliminate risk of resource starvation
            if (trainMatrix != null) trainMatrix.dispose();
            if (evalMatrix != null) evalMatrix.dispose();
        }
    }

    private float calculateMatrixLogLoss(Booster booster, DMatrix matrix, float[] trueLabels) throws Exception {
        float[][] predictions = booster.predict(matrix);
        double totalLogLoss = 0.0;
        int length = trueLabels.length;

        for (int i = 0; i < length; i++) {
            float pred = Math.max(1e-15f, Math.min(1.0f - 1e-15f, predictions[i][0]));
            float actual = trueLabels[i];
            totalLogLoss += -((actual * Math.log(pred)) + ((1.0 - actual) * Math.log(1.0 - pred)));
        }
        return (float) (totalLogLoss / length);
    }

    private float calculateCurrentChampionLoss(float[] evalFlatFeatures, int totalFeatures, float[] trueLabels) throws Exception {
        double totalLogLoss = 0.0;
        int length = trueLabels.length;
        for (int i = 0; i < length; i++) {
            // Slice the actual eval features for this sample — no placeholder zeroes
            float[] sampleFeatures = java.util.Arrays.copyOfRange(
                evalFlatFeatures, i * totalFeatures, (i + 1) * totalFeatures);
            float pred = Math.max(1e-15f, Math.min(1.0f - 1e-15f, modelService.predict(sampleFeatures)));
            float actual = trueLabels[i];
            totalLogLoss += -((actual * Math.log(pred)) + ((1.0 - actual) * Math.log(1.0 - pred)));
        }
        return (float) (totalLogLoss / length);
    }
}
