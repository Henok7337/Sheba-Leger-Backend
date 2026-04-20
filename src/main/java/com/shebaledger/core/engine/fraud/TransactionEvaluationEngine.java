package com.shebaledger.core.engine.fraud;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * TransactionEvaluationEngine
 * INTEGRATED: Orchestrates heuristic and AI filters using the Core Transaction entity.
 * Preserves the AI-specific 0.8 threshold logic to minimize false positives.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionEvaluationEngine {

    private final List<RuleFilter> registeredFilters;
    private final FraudRuleRepository ruleRepository;
    private final ObjectMapper objectMapper;

    /**
     * Evaluates a transaction against all active rules.
     * Returns a list of assessments that exceeded the required risk thresholds.
     */
    public List<FraudAssessment> evaluate(Transaction transaction) {
        List<FraudAssessment> results = new ArrayList<>();
        
        try {
            // 1. Fetch active rules for the tenant/NGO
            List<FraudRule> activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(transaction.getGroup().getId());

            for (FraudRule rule : activeRules) {
                // 2. Execute filters matching the rule category
                registeredFilters.stream()
                    .filter(f -> f.supports(rule.getCategory()))
                    .forEach(filter -> {
                        FraudAssessment assessment = filter.evaluate(transaction, rule);
                        double riskScore = assessment.getRiskScore();

                        // 3. AI-Specific Threshold Logic preservation
                        // AI requires 0.8 (80% confidence), Heuristics require 0.6
                        boolean isAi = filter.getFilterName().contains("XGBoost");
                        double requiredThreshold = isAi ? 0.8 : 0.6;

                        if (riskScore >= requiredThreshold) {
                            // Map the logic for dynamic severity into the assessment
                            assessment.setSeverity(calculateSeverity(isAi, riskScore));
                            assessment.setEvidenceData(objectMapper.valueToTree(transaction));
                            results.add(assessment);
                        }
                    });
            }
        } catch (Exception e) {
            log.error("Fraud Engine evaluation failure: {}", e.getMessage());
        }
        return results;
    }

    private String calculateSeverity(boolean isAiTriggered, double score) {
        if (isAiTriggered && score >= 0.9) return "CRITICAL";
        if (score >= 0.8) return "HIGH";
        return "MEDIUM";
    }
}
