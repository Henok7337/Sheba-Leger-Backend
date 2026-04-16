package com.shebaledger.fraud_detection.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.fraud_detection.entity.FraudAlert;
import com.shebaledger.fraud_detection.entity.FraudRule;
import com.shebaledger.fraud_detection.repository.FraudAlertRepository;
import com.shebaledger.fraud_detection.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * TransactionEvaluationEngine
 * Integrated with Spring Boot 4.0.3 and XGBoost AI Model.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionEvaluationEngine {

    private final List<RuleFilter> registeredFilters;
    private final FraudRuleRepository ruleRepository;
    private final FraudAlertRepository alertRepository;
    private final ObjectMapper objectMapper;

    public void evaluate(Map<String, Object> transactionData) {
        try {
            UUID tenantId = UUID.fromString(transactionData.get("tenantId").toString());
            UUID memberId = UUID.fromString(transactionData.get("memberId").toString());
            
            log.info("Evaluating AI & Heuristic risk for User: {} in Tenant: {}", memberId, tenantId);

            // 1. Fetch active rules for this tenant
            List<FraudRule> activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(tenantId);

            for (FraudRule rule : activeRules) {
                // 2. Execute filters matching the rule category
                registeredFilters.stream()
                    .filter(f -> f.supports(rule.getCategory()))
                    .forEach(filter -> {
                        double riskScore = filter.calculateRisk(transactionData, rule);
                        
                        // 3. AI-Specific Threshold logic
                        // We use the 0.8 threshold we agreed on for AI to reduce false alarms
                        double requiredThreshold = (filter instanceof XGBoostFilter) ? 0.8 : 0.6;

                        if (riskScore >= requiredThreshold) {
                            createAlert(tenantId, memberId, rule, riskScore, filter.getReason(), transactionData, filter instanceof XGBoostFilter);
                        }
                    });
            }
        } catch (Exception e) {
            log.error("Engine Evaluation Failure: {}", e.getMessage());
        }
    }

    private void createAlert(UUID tenantId, UUID userId, FraudRule rule, 
                             double score, String reason, Map<String, Object> data, boolean isAiTriggered) {
        try {
            JsonNode secureEvidence = objectMapper.valueToTree(data);

            // If AI triggered it, we bump severity to CRITICAL automatically if score is high
            String calculatedSeverity = (isAiTriggered && score >= 0.9) ? "CRITICAL" : 
                                      (score >= 0.8 ? "HIGH" : "MEDIUM");

            FraudAlert alert = FraudAlert.builder()
                .tenantId(tenantId)
                .userId(userId)
                .ruleId(rule.getId())
                .alertType(isAiTriggered ? "AI_MODEL_DETECTION" : rule.getRuleName())
                .severity(calculatedSeverity)
                .riskScore(score)
                .alertDetails(reason)
                .justification(isAiTriggered ? "Machine Learning Pattern Match" : "Heuristic trigger: " + rule.getCategory())
                .evidenceData(secureEvidence)
                .status("OPEN")
                .build();

            alertRepository.save(alert);
            log.warn("FRAUD ALERT PERSISTED: {} | Source: {} | Risk: {}", 
                rule.getRuleName(), (isAiTriggered ? "XGBoost" : "Heuristic"), score);

        } catch (Exception e) {
            log.error("Failed to persist fraud alert: {}", e.getMessage());
        }
    }
}
