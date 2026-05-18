package com.shebaledger.fraud_detection.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.ShadowEvaluationResult;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.FraudRuleRepository;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.ShadowEvaluationResultRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Async;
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
    private final ShadowEvaluationResultRepository shadowResultRepository;
    private final ObjectMapper objectMapper;

    // SHADOW MODE: Experimental filters that run alongside production but don't create alerts
    private final List<RuleFilter> shadowFilters = List.of(); // Can be configured via properties

    public void evaluate(Map<String, Object> transactionData, Transaction transaction) {
        try {
            // Extract IDs safely from transaction entity instead of brittle map parsing
            if (transaction == null || transaction.getGroup() == null || transaction.getMember() == null) {
                log.warn("Transaction or referenced entities are null, skipping evaluation");
                return;
            }
            
            UUID tenantId = transaction.getGroup().getId();
            UUID memberId = transaction.getMember().getId();

            log.info("Evaluating AI & Heuristic risk for User: {} in Tenant: {}", memberId, tenantId);

            EvaluationContext context = new EvaluationContext();
            context.putMemberStats(memberId, Map.of(
                    "groupId", tenantId,
                    "transactionId", transaction.getId(),
                    "transactionAmount", transaction.getAmount(),
                    "transactionType", transaction.getType() != null ? transaction.getType().name() : "UNKNOWN"
            ));
            context.putTransactions(memberId, List.of(transaction));

            // 1. Fetch active rules for this tenant
            List<FraudRule> activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(tenantId);

            for (FraudRule rule : activeRules) {
                Map<String, Object> enrichedData = new HashMap<>(transactionData);
                enrichedData.put("threshold", rule.getThresholdValue().doubleValue());

                for (RuleFilter filter : registeredFilters) {
                    if (!filter.supports(rule.getCategory())) {
                        continue;
                    }

                    FraudAssessment assessment = filter.evaluateWithContext(transaction, rule, context);
                    double riskScore;
                    String reason;

                    if (assessment != null && assessment.getReason() != null && !assessment.getReason().equals("evaluate() is not supported by this filter")) {
                        riskScore = assessment.getRiskScore();
                        reason = assessment.getReason();
                    } else {
                        riskScore = filter.calculateRisk(enrichedData);
                        reason = filter.getReason();
                    }

                    double requiredThreshold;
                    boolean isUncertain = enrichedData.containsKey("ai_uncertain") &&
                                         Boolean.TRUE.equals(enrichedData.get("ai_uncertain"));

                    if (isUncertain) {
                        requiredThreshold = 0.3;
                        log.info("AI uncertainty detected for member {} - prioritizing for human review", memberId);
                    } else {
                        requiredThreshold = (filter instanceof XGBoostFilter) ? 0.8 : 0.6;
                    }

                    if (riskScore >= requiredThreshold) {
                        createAlert(tenantId, memberId, rule, riskScore, reason, enrichedData, filter instanceof XGBoostFilter);
                    }
                }
            }

            // SHADOW MODE: Run experimental filters for A/B testing (no alerts created)
            runShadowEvaluation(transactionData, tenantId, memberId, transaction);

        } catch (Exception e) {
            log.error("Engine Evaluation Failure: {}", e.getMessage());
        }
    }

    /**
     * SHADOW MODE: Runs experimental filters alongside production for testing.
     * Results are logged and persisted for A/B testing analytics.
     */
    @Async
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

            try {
                alertRepository.save(alert);
                log.warn("FRAUD ALERT PERSISTED: {} | Source: {} | Risk: {}",
                    rule.getRuleName(), (isAiTriggered ? "XGBoost" : "Heuristic"), score);
            } catch (DataIntegrityViolationException e) {
                log.debug("Duplicate alert for transaction {} and rule {} already exists", txId, rule.getRuleName());
            }

        } catch (Exception e) {
            log.error("Failed to persist fraud alert: {}", e.getMessage());
        }
    }
}

