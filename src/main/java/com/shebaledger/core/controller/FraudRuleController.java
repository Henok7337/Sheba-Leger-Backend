package com.shebaledger.core.controller;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.repository.FraudRuleRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Fraud configuration endpoints.
 * Exposes the fraud-rule management API under the fraud controller namespace.
 */
@Slf4j
@RestController
@RequestMapping("/v1/fraud/rules")
@RequiredArgsConstructor
@SecurityRequirement(name = "oauth2")
public class FraudRuleController {

    private final FraudRuleRepository ruleRepository;

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<List<FraudRule>> getAllRules(@RequestParam(required = false) UUID tenantId) {
        log.info("Fetching fraud rules list. Isolation Filter - Tenant ID: {}", tenantId);
        if (tenantId != null) {
            return ResponseEntity.ok(ruleRepository.findByTenantIdAndIsActiveTrue(tenantId));
        }
        return ResponseEntity.ok(ruleRepository.findAll());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<FraudRule> getRuleById(@PathVariable UUID id) {
        log.info("Fetching details for fraud rule profile: {}", id);
        return ruleRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN')")
    public ResponseEntity<FraudRule> createRule(@RequestBody FraudRule newRule) {
        log.info("Initializing new operational rule parameters type: {} for tenant context: {}", 
            newRule.getCategory(), newRule.getTenantId());
        
        // Safety guard for baseline schema consistency
        if (newRule.getTenantId() == null) {
            return ResponseEntity.badRequest().build();
        }
        
        FraudRule savedRule = ruleRepository.save(newRule);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedRule);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<FraudRule> updateRule(@PathVariable UUID id, @RequestBody FraudRule updatedRule) {
        log.info("Updating analytical criteria settings on fraud rule config: {}", id);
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
        log.info("Toggling evaluation state execution switch for rule configuration: {}", id);
        return ruleRepository.findById(id)
                .map(rule -> {
                    rule.setActive(!rule.isActive());
                    ruleRepository.save(rule);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN')")
    public ResponseEntity<List<FraudRule>> createRulesBatch(@RequestBody List<FraudRule> newRules) {
        log.info("Batch creating {} fraud rules", newRules == null ? 0 : newRules.size());
        if (newRules == null || newRules.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        List<FraudRule> saved = ruleRepository.saveAll(newRules);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
