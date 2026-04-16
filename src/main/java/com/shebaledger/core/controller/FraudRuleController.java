package com.shebaledger.fraud_detection.controller;

import com.shebaledger.fraud_detection.entity.FraudRule;
import com.shebaledger.fraud_detection.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * FraudRuleController
 * REST endpoints for NGO Admins to dynamically update fraud_rules criteria.
 * This ensures the system stays flexible as local transaction patterns evolve.
 */
@RestController
@RequestMapping("/api/v1/fraud-rules")
@RequiredArgsConstructor
public class FraudRuleController {

    private final FraudRuleRepository ruleRepository;

    /**
     * Retrieves all active and inactive fraud detection rules.
     */
    @GetMapping
    public ResponseEntity<List<FraudRule>> getAllRules() {
        return ResponseEntity.ok(ruleRepository.findAll());
    }

    /**
     * Fetches a specific rule by its unique ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<FraudRule> getRuleById(@PathVariable UUID id) {
        return ruleRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Updates rule parameters (e.g., changing a threshold or risk level).
     */
    @PutMapping("/{id}")
    public ResponseEntity<FraudRule> updateRule(@PathVariable UUID id, @RequestBody FraudRule updatedRule) {
        return ruleRepository.findById(id)
                .map(rule -> {
                    rule.setThresholdValue(updatedRule.getThresholdValue());
                    rule.setActive(updatedRule.isActive());
                    rule.setRiskLevel(updatedRule.getRiskLevel());
                    rule.setDescription(updatedRule.getDescription());
                    return ResponseEntity.ok(ruleRepository.save(rule));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Quick toggle to enable or disable a rule (e.g., disabling Benford check for a specific pilot).
     */
    @PatchMapping("/{id}/toggle")
    public ResponseEntity<Void> toggleRule(@PathVariable UUID id) {
        return ruleRepository.findById(id)
                .map(rule -> {
                    rule.setActive(!rule.isActive());
                    ruleRepository.save(rule);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
