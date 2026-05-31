package com.shebaledger.fraud_detection.service;

import com.shebaledger.core.service.XGBoostModelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Autonomous supervisor service designed to monitor live fraud score distributions.
 * Detects structural concept drift and flags decay markers to trigger early optimization loops.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelDriftMonitorService {

    private final XGBoostModelService modelService;
    
    // In-memory sliding window queue representing recent inference results
    private final ConcurrentLinkedQueue<Float> scoreWindow = new ConcurrentLinkedQueue<>();
    private final AtomicInteger windowSize = new AtomicInteger(0);
    
    private static final int SYSTEM_WINDOW_LIMIT = 5000;
    private static final float HISTORICAL_MEAN_BASELINE = 0.12f; 
    private static final float DRIFT_TOLERANCE_THRESHOLD = 0.08f; 

    /**
     * Registers a live transaction inference prediction score into the statistical distribution window.
     * Evaluates sliding aggregates to catch sudden macro-shifts in user activities.
     *
     * @param predictionScore Direct float score emitted from the live model booster matrix.
     */
    public void trackInferenceMetric(float predictionScore) {
        scoreWindow.add(predictionScore);
        
        if (windowSize.incrementAndGet() > SYSTEM_WINDOW_LIMIT) {
            Float removed = scoreWindow.poll();
            if (removed != null) {
                windowSize.decrementAndGet();
            }
        }

        // Periodically run drift metric evaluation once the window reaches operating capacity
        if (windowSize.get() >= 1000 && windowSize.get() % 500 == 0) {
            evaluateConceptDrift();
        }
    }

    /**
     * Executes statistical variance checks across the streaming distribution window.
     */
    private void evaluateConceptDrift() {
        double totalSum = 0.0;
        int currentCount = windowSize.get();

        for (Float score : scoreWindow) {
            totalSum += score;
        }

        double movingAverage = totalSum / currentCount;
        double currentDeviation = Math.abs(movingAverage - HISTORICAL_MEAN_BASELINE);

        log.debug("Fraud distribution analytics - Window Size: {}, Mean Score: {}, Deviation: {}", 
                currentCount, movingAverage, currentDeviation);

        if (currentDeviation > DRIFT_TOLERANCE_THRESHOLD) {
            log.warn("🚨 Concept Drift Warning: Live risk score distribution mean (value: {}) " +
                    "deviates from historical baseline limit ({}). System behavior profile changed.", 
                    movingAverage, HISTORICAL_MEAN_BASELINE);
            
            // Dispatch urgent background native refinement requests
            triggerEarlyModelRefinement();
        }
    }

    private void triggerEarlyModelRefinement() {
        // Only trigger emergency retrain if the feedback buffer has meaningful data.
        // Without this guard, drift detection on a new deployment (empty buffer) would
        // spin endlessly and log "buffer is empty — skipping" on every 500th inference.
        if (!modelService.hasEnoughConfidentSamples()) {
            log.info("Drift detected but buffer has fewer than {} confirmed examples per class — " +
                     "skipping emergency retrain. Waiting for more human feedback.",
                     com.shebaledger.core.service.XGBoostModelService.MIN_SAMPLES_PER_CLASS);
            return;
        }
        log.info("Drift threshold breached and buffer is ready — triggering immediate mini-batch retrain.");
        try {
            modelService.performPeriodicRetraining();
        } catch (Exception e) {
            log.error("Drift-induced retraining failed: {}", e.getMessage());
        }
    }
}
