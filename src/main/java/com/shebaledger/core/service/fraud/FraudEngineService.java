package com.shebaledger.core.service.fraud;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.engine.fraud.RuleFilter;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * FraudEngineService
 * NEW: Standalone orchestrator for the AI Fraud Detection System.
 * This is created to avoid modifying existing Core Server service code.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudEngineService {

    private final List<RuleFilter> filters;
    private final FraudRuleRepository ruleRepository;
    private final FraudAlertRepository alertRepository;
    private final ObjectMapper objectMapper;

    /**
     * Entry point for the new AI fraud logic.
     * Can be called from the existing FraudService or TransactionService.
     */
    @Transactional
    public void runAdvancedAnalysis(Transaction transaction) {
        if (transaction == null || transaction.getGroup() == null) {
            log.warn("Skipping fraud analysis: Transaction or Group is null");
            return;
        }

        // 1. Fetch AI/Heuristic rules for this specific NGO/Tenant
        List<FraudRule> activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(
                transaction.getGroup().getTenantId()
        );

        for (FraudRule rule : activeRules) {
            filters.stream()
                .filter(f -> f.supports(rule.getCategory()))
                .forEach(filter -> {
                    // 2. Evaluate using the new Filter logic (XGBoost, Benford, etc.)
                    FraudAssessment assessment = filter.evaluate(transaction, rule);

                    // 3. Compare risk score to the specific rule's threshold
                    if (assessment.getRiskScore() >= rule.getThresholdValue().doubleValue()) {
                        createAdvancedAlert(transaction, rule, assessment);
                    }
                });
        }
    }

    private void createAdvancedAlert(Transaction transaction, FraudRule rule, FraudAssessment assessment) {
        log.warn("AI ALERT: Rule '{}' triggered. Score: {}", rule.getRuleName(), assessment.getRiskScore());

        FraudAlert alert = FraudAlert.builder()
                .member(transaction.getMember())
                .group(transaction.getGroup())
                .transaction(transaction)
                .ruleId(rule.getId())
                .severity(mapScoreToSeverity(assessment.getRiskScore()))
                // Using the new Enum value we added to the entity
                .alertType(FraudAlert.AlertType.AI_MODEL_DETECTION)
                .description(assessment.getReason())
                .riskScore(assessment.getRiskScore())
                .justification(assessment.getFilterName() + " justification: " + assessment.getReason())
                // Snapshot for the Audit trail (JSONB)
                .evidenceData(objectMapper.valueToTree(transaction))
                .isActive(true)
                .build();

        alertRepository.save(alert);
    }

    private FraudAlert.Severity mapScoreToSeverity(Double score) {
        if (score >= 0.9) return FraudAlert.Severity.CRITICAL;
        if (score >= 0.7) return FraudAlert.Severity.HIGH;
        if (score >= 0.4) return FraudAlert.Severity.MEDIUM;
        return FraudAlert.Severity.LOW;
    }
}
