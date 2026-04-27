package com.shebaledger.core.controller;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.repository.FraudRuleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * FraudRuleController
 * INTEGRATED: Moved to Core Server.
 * Provides endpoints for NGO Admins to dynamically update heuristic criteria.
 */
@RestController
@RequestMapping("/api/v1/fraud-rules")
@RequiredArgsConstructor
@Tag(name = "Fraud Configuration", description = "Manage detection thresholds and active rules")
public class FraudRuleController {

    private final FraudRuleRepository ruleRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'COMPLIANCE')")
    @Operation(summary = "List all rules", description = "Retrieves all active and inactive fraud detection rules.")
    public ResponseEntity<List<FraudRule>> getAllRules() {
        return ResponseEntity.ok(ruleRepository.findAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COMPLIANCE')")
    public ResponseEntity<FraudRule> getRuleById(@PathVariable UUID id) {
        return ruleRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update rule", description = "Change thresholds or risk levels for a specific rule.")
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

    @PatchMapping("/{id}/toggle")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Toggle rule status", description = "Quickly enable or disable a heuristic check.")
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
