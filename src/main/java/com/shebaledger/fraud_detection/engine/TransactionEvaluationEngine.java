package com.shebaledger.fraud_detection.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.FraudRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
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

    // SHADOW MODE: Experimental filters that run alongside production but don't create alerts
    private final List<RuleFilter> shadowFilters = List.of(); // Can be configured via properties

    public void evaluate(Map<String, Object> transactionData) {
        try {
            UUID tenantId = UUID.fromString(transactionData.get("tenantId").toString());
            UUID memberId = UUID.fromString(transactionData.get("memberId").toString());

            log.info("Evaluating AI & Heuristic risk for User: {} in Tenant: {}", memberId, tenantId);

            // 1. Fetch active rules for this tenant
            List<FraudRule> activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(tenantId);

            for (FraudRule rule : activeRules) {
                // Add rule-specific data to the payload
                Map<String, Object> enrichedData = new HashMap<>(transactionData);
                enrichedData.put("threshold", rule.getThresholdValue().doubleValue());
                
                // 2. Execute filters matching the rule category
                registeredFilters.stream()
                    .filter(f -> f.supports(rule.getCategory()))
                    .forEach(filter -> {
                        double riskScore = filter.calculateRisk(enrichedData);
                        double requiredThreshold;

                        // ACTIVE LEARNING: Check if AI is uncertain and prioritize for human review
                        boolean isUncertain = enrichedData.containsKey("ai_uncertain") &&
                                             (Boolean) enrichedData.get("ai_uncertain");

                        if (isUncertain) {
                            // Reduce threshold for uncertain predictions to ensure human review
                            requiredThreshold = 0.3;
                            log.info("AI uncertainty detected for member {} - prioritizing for human review", memberId);
                        } else {
                            // 3. AI-Specific Threshold logic
                            // We use the 0.8 threshold we agreed on for AI to reduce false alarms
                            requiredThreshold = (filter instanceof XGBoostFilter) ? 0.8 : 0.6;
                        }

                        if (riskScore >= requiredThreshold) {
                            createAlert(tenantId, memberId, rule, riskScore, filter.getReason(), enrichedData, filter instanceof XGBoostFilter);
                        }
                    });
            }

            // SHADOW MODE: Run experimental filters for A/B testing (no alerts created)
            runShadowEvaluation(transactionData, tenantId, memberId);

        } catch (Exception e) {
            log.error("Engine Evaluation Failure: {}", e.getMessage());
        }
    }

    /**
     * SHADOW MODE: Runs experimental filters alongside production for testing.
     * Results are logged but no alerts are created.
     */
    private void runShadowEvaluation(Map<String, Object> transactionData, UUID tenantId, UUID memberId) {
        if (shadowFilters.isEmpty()) {
            return;
        }

        log.debug("Running shadow evaluation for member {} in tenant {}", memberId, tenantId);

        for (RuleFilter shadowFilter : shadowFilters) {
            try {
                // Use a copy of the data for shadow testing
                Map<String, Object> shadowData = new HashMap<>(transactionData);
                shadowData.put("threshold", 0.5); // Default threshold for shadow testing

                double shadowRisk = shadowFilter.calculateRisk(shadowData);

                log.info("SHADOW RESULT: Filter={}, Member={}, Tenant={}, Risk={:.3f}, Reason={}",
                    shadowFilter.getFilterName(), memberId, tenantId, shadowRisk, shadowFilter.getReason());

                // TODO: Store shadow results in a separate table for analysis
                // This could be used for A/B testing and gradual rollout

            } catch (Exception e) {
                log.warn("Shadow filter {} failed for member {}: {}", shadowFilter.getFilterName(), memberId, e.getMessage());
            }
        }
    }

    private void createAlert(UUID tenantId, UUID userId, FraudRule rule,
                             double score, String reason, Map<String, Object> data, boolean isAiTriggered) {
        try {
            // PREVENT DOUBLE DB PERSISTENCE: Check for existing alert for same rule/transaction
            String txId = data.get("txId") != null ? data.get("txId").toString() : null;
            if (txId != null) {
                boolean alertExists = alertRepository.existsByTransaction_IdAndRuleId(UUID.fromString(txId), rule.getId());
                if (alertExists) {
                    log.debug("Skipping duplicate alert for transaction {} and rule {}", txId, rule.getRuleName());
                    return;
                }
            }

            JsonNode secureEvidence = objectMapper.valueToTree(data);

            // If AI triggered it, we bump severity to CRITICAL automatically if score is high
            FraudAlert.Severity calculatedSeverity = (isAiTriggered && score >= 0.9)
                    ? FraudAlert.Severity.CRITICAL
                    : (score >= 0.8 ? FraudAlert.Severity.HIGH : FraudAlert.Severity.MEDIUM);

            FraudAlert.AlertType alertType = switch (rule.getCategory()) {
                case VELOCITY -> FraudAlert.AlertType.VELOCITY_VIOLATION;
                case BENFORD -> FraudAlert.AlertType.ROUND_NUMBER_ANOMALY;
                case LIMIT -> FraudAlert.AlertType.UNUSUAL_WITHDRAWAL;
                default -> FraudAlert.AlertType.ACCOUNT_TAKEOVER_RISK;
            };

            FraudAlert alert = FraudAlert.builder()
                .alertType(alertType)
                .severity(calculatedSeverity)
                .description(reason != null && !reason.isBlank() ? reason : "Fraud rule triggered: " + rule.getRuleName())
                .isActive(true)
                .build();

            alertRepository.save(alert);
            log.warn("FRAUD ALERT PERSISTED: {} | Source: {} | Risk: {}",
                rule.getRuleName(), (isAiTriggered ? "XGBoost" : "Heuristic"), score);

        } catch (Exception e) {
            log.error("Failed to persist fraud alert: {}", e.getMessage());
        }
    }
}

