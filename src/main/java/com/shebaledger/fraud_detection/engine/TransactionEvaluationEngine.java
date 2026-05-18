package com.shebaledger.fraud_detection.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.ShadowEvaluationResult;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.FraudRuleRepository;
import com.shebaledger.core.repository.ShadowEvaluationResultRepository;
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
 * OPTIMIZED: Implemented EvaluationContext mapping to eliminate severe N+1 database roundtrips.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionEvaluationEngine {

    private final List<RuleFilter> registeredFilters;
    private final FraudRuleRepository ruleRepository;
    private final FraudAlertRepository alertRepository;
    private final ShadowEvaluationResultRepository shadowResultRepository;
    private final ObjectMapper objectMapper;

    // SHADOW MODE: Experimental filters that run alongside production but don't create alerts
    private final List<RuleFilter> shadowFilters = List.of(); // Can be configured via properties

    /**
     * Standard entrypoint for evaluating single ad-hoc transactions.
     * Creates an isolated context fallback to remain backward compatible.
     */
    public void evaluate(Map<String, Object> transactionData, Transaction transaction) {
        // Build an isolated, single-transaction evaluation context to bypass sequential loops
        EvaluationContext context = new EvaluationContext();
        if (transaction != null && transaction.getMember() != null) {
            context.setMemberId(transaction.getMember().getId());
        }
        evaluate(transactionData, transaction, context);
    }

    /**
     * Optimized entrypoint designed to support stateful context sharing over sync batches.
     * Propagates bulk pre-fetched metrics down into standard context evaluation.
     */
    public void evaluate(Map<String, Object> transactionData, Transaction transaction, EvaluationContext context) {
        try {
            // Extract IDs safely from transaction entity instead of brittle map parsing
            if (transaction == null || transaction.getGroup() == null || transaction.getMember() == null) {
                log.warn("Transaction or referenced entities are null, skipping evaluation");
                return;
            }
            
            UUID tenantId = transaction.getGroup().getId();
            UUID memberId = transaction.getMember().getId();

            log.info("Evaluating AI & Heuristic risk for User: {} in Tenant: {}", memberId, tenantId);

            // 1. Fetch active rules for this tenant
            List<FraudRule> activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(tenantId);

            for (FraudRule rule : activeRules) {
                // Add rule-specific data and the bulk evaluation context references to the payload
                Map<String, Object> enrichedData = new HashMap<>(transactionData);
                enrichedData.put("threshold", rule.getThresholdValue().doubleValue());
                enrichedData.put("evaluationContext", context);
                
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
                            createAlert(tenantId, memberId, rule, riskScore, filter.getReason(), enrichedData, filter instanceof XGBoostFilter, transaction);
                        }
                    });
            }

            // SHADOW MODE: Run experimental filters for A/B testing (no alerts created)
            runShadowEvaluation(transactionData, tenantId, memberId, transaction);

        } catch (Exception e) {
            log.error("Engine Evaluation Failure for transaction: ", e);
        }
    }

    /**
     * SHADOW MODE: Runs experimental filters alongside production for testing.
     * Results are logged and persisted for A/B testing analytics.
     */
    private void runShadowEvaluation(Map<String, Object> transactionData, UUID tenantId, UUID memberId, Transaction transaction) {
        if (shadowFilters.isEmpty()) {
            return;
        }

        log.debug("Running shadow evaluation for member {} in tenant {}", memberId, tenantId);

        for (RuleFilter shadowFilter : shadowFilters) {
            try {
                long startTime = System.currentTimeMillis();

                // Use a copy of the data for shadow testing
                Map<String, Object> shadowData = new HashMap<>(transactionData);
                shadowData.put("threshold", 0.5); // Default threshold for shadow testing

                double shadowRisk = shadowFilter.calculateRisk(shadowData);
                long processingTime = System.currentTimeMillis() - startTime;

                // Determine if this would trigger an alert
                boolean wouldAlert = shadowRisk >= 0.5; // Using 0.5 as default threshold
                FraudAlert.Severity severity = null;
                FraudAlert.AlertType alertType = null;

                if (wouldAlert) {
                    if (shadowRisk >= 0.8) {
                        severity = FraudAlert.Severity.CRITICAL;
                    } else if (shadowRisk >= 0.6) {
                        severity = FraudAlert.Severity.HIGH;
                    } else {
                        severity = FraudAlert.Severity.MEDIUM;
                    }
                    alertType = FraudAlert.AlertType.AI_MODEL_DETECTION; // Default for shadow mode
                }

                log.info("SHADOW RESULT: Filter={}, Member={}, Tenant={}, Risk={:.3f}, WouldAlert={}, ProcessingTime={}ms",
                    shadowFilter.getFilterName(), memberId, tenantId, shadowRisk, wouldAlert, processingTime);

                // Persist shadow evaluation result for analytics
                ShadowEvaluationResult result = ShadowEvaluationResult.builder()
                    .transaction(transaction)
                    .member(transaction.getMember())
                    .group(transaction.getGroup())
                    .modelVersion(shadowFilter.getFilterName()) // Use filter name as model version
                    .riskScore(shadowRisk)
                    .wouldAlert(wouldAlert)
                    .severity(severity)
                    .alertType(alertType)
                    .processingTimeMs(processingTime)
                    .isExperimental(true)
                    .evaluationDetails(objectMapper.valueToTree(Map.of(
                        "filterName", shadowFilter.getFilterName(),
                        "reason", shadowFilter.getReason(),
                        "threshold", 0.5
                    )))
                    .build();

                shadowResultRepository.save(result);

            } catch (Exception e) {
                log.warn("Shadow filter {} failed for member {}: {}", shadowFilter.getFilterName(), memberId, e.getMessage());
            }
        }
    }

    private void createAlert(UUID tenantId, UUID userId, FraudRule rule,
                             double score, String reason, Map<String, Object> data, boolean isAiTriggered, Transaction transaction) {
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

            // Remove internal transient evaluation objects before writing metadata history fields
            Map<String, Object> evidenceCleanMap = new HashMap<>(data);
            evidenceCleanMap.remove("evaluationContext");
            JsonNode secureEvidence = objectMapper.valueToTree(evidenceCleanMap);

            // If AI triggered it, we bump severity to CRITICAL automatically if score is high
            // Fix: Fixed missing entity assignment in original constructor block below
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
                .group(transaction.getGroup())
                .member(transaction.getMember())
                .transaction(transaction)
                .alertType(alertType)
                .severity(calculatedSeverity)
                .description(reason != null && !reason.isBlank() ? reason : "Fraud rule triggered: " + rule.getRuleName())
                .riskScore(score)
                .justification(reason)
                .evidenceData(secureEvidence)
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
