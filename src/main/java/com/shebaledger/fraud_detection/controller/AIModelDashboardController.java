package com.shebaledger.fraud_detection.controller;

import com.shebaledger.fraud_detection.service.XGBoostModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.beans.factory.ObjectProvider;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/fraud/ai-status")
@RequiredArgsConstructor
public class AIModelDashboardController {

    private final ObjectProvider<XGBoostModelService> modelServiceProvider;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getModelStatus() {
        Map<String, Object> status = new HashMap<>();

        XGBoostModelService modelService = modelServiceProvider.getIfAvailable();
        boolean isReady = modelService != null && modelService.isModelLoaded();

        status.put("modelName", "Sheba_XGBoost_v1");
        status.put("status", isReady ? "ACTIVE" : "DISABLED");
        status.put("version", "2026.04.14");
        status.put("threshold", 0.80);
        status.put("engineCompatibility", "Spring Boot 4.0.3");

        return ResponseEntity.ok(status);
    }
}

