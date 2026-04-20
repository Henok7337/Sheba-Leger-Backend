package com.shebaledger.core.service;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.DMatrix;
import ml.dmlc.xgboost4j.java.XGBoost;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;

@Service
@Slf4j
public class XGBoostModelService {

    private Booster booster;
    private final float THRESHOLD = 0.8f; // 80% certainty threshold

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
     * Features must be in this exact order:
     * [step, amount, oldbalanceOrg, newbalanceOrig, user_id_numeric, type_numeric, time_delta]
     */
    public boolean isModelLoaded() {
        return this.booster != null;
    }

    public boolean isFraudulent(float[] featureArray) {
        if (booster == null) return false;

        try {
            // Convert the Java array to a DMatrix (XGBoost format)
            DMatrix matrix = new DMatrix(featureArray, 1, featureArray.length);
            float[][] predictions = booster.predict(matrix);
            
            float probability = predictions[0][0];
            log.debug("AI Evaluation - Fraud Probability: {}%", (probability * 100));

            return probability >= THRESHOLD;
        } catch (Exception e) {
            log.error("AI Prediction failed: {}", e.getMessage());
            return false;
        }
    }
}
