package com.shebaledger.fraud_detection.service;

import ml.dmlc.xgboost4j.java.DMatrix;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * Resource manager designed to eliminate off-heap memory leaks when interacting
 * with native C++ objects via the XGBoost4J JNI boundary layer.
 */
@Slf4j
@Component
public class ModelMemoryManager {

    /**
     * Executes native data vector allocations safely inside a deterministic lifestyle block,
     * ensuring memory pointers are freed immediately after execution completes.
     */
    public <T> T executeWithSafeMatrix(float[] data, int rows, int cols, Function<DMatrix, T> matrixOperation) {
        DMatrix nativeMatrix = null;
        try {
            // Materialize data arrays across the JNI off-heap address space
            nativeMatrix = new DMatrix(data, rows, cols);
            return matrixOperation.apply(nativeMatrix);
        } catch (Exception e) {
            log.error("❌ Exception occurred during off-heap native matrix processing: {}", e.getMessage(), e);
            throw new RuntimeException("Native matrix mathematical execution failed", e);
        } finally {
            // Explicitly force native memory recovery mechanisms
            if (nativeMatrix != null) {
                try {
                    nativeMatrix.dispose();
                    log.debug("🗑️ Native off-heap DMatrix resource successfully deallocated.");
                } catch (Exception disposeEx) {
                    log.error("⚠️ Error releasing native memory address segment: {}", disposeEx.getMessage());
                }
            }
        }
    }
}
