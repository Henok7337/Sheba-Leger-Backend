package com.shebaledger.core.controller;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.repository.FraudRuleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Fraud configuration endpoints.
 * Exposes the fraud-rule management API under the fraud controller namespace.
 */
@RestController
@RequestMapping({"/api/v1/fraud-rules", "/v1/fraud/rules"})
@RequiredArgsConstructor
@SecurityRequirement(name = "oauth2")
public class FraudRuleController {

    private final FraudRuleRepository ruleRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<List<FraudRule>> getAllRules() {
        return ResponseEntity.ok(ruleRepository.findAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<FraudRule> getRuleById(@PathVariable UUID id) {
        return ruleRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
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
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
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
