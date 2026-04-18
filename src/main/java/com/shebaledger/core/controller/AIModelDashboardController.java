package com.shebaledger.core.controller;

import com.shebaledger.core.service.XGBoostModelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * AIModelDashboardController
 * Provides visibility into the health of the Sheba Ledger AI.
 * INTEGRATED: Mapped to Core Server package and service structure.
 */
@RestController
@RequestMapping("/api/v1/fraud/ai-status")
@RequiredArgsConstructor
public class AIModelDashboardController {

    private final XGBoostModelService modelService;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getModelStatus() {
        Map<String, Object> status = new HashMap<>();
        
        // Logic to check if the booster is initialized
        boolean isReady = modelService.isModelLoaded(); 
        
        status.put("modelName", "Sheba_XGBoost_v1");
        status.put("status", isReady ? "ACTIVE" : "ERROR");
        status.put("version", "2026.04.14");
        status.put("threshold", 0.80);
        status.put("engineCompatibility", "Sheba-Ledger-Core-V1");
        
        return ResponseEntity.ok(status);
    }
}
