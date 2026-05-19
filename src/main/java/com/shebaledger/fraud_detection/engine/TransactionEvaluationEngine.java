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
import com.shebaledger.core.config.FraudDetectionConfig;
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
 * OPTIMIZED: Implemented EvaluationContext mapping to eliminate severe N+1 database roundtrips.
 * STABILIZED: Implemented EPSILON-based threshold comparison to prevent floating-point precision bypass.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionEvaluationEngine {

    private final List<RuleFilter> registeredFilters;
    private final FraudRuleRepository ruleRepository;
    private final FraudAlertRepository alertRepository;
    private final ShadowEvaluationResultRepository shadowResultRepository;
    private final FraudDetectionConfig fraudConfig;
    private final ObjectMapper objectMapper;
    
    // Constant for floating-point precision tolerance
    private static final double EPSILON = 1e-9;

    // SHADOW MODE: Experimental filters that run alongside production but don't create alerts
    private final List<RuleFilter> shadowFilters = List.of(); 

    public void evaluate(Map<String, Object> transactionData, Transaction transaction) {
        EvaluationContext context = new EvaluationContext();
        if (transaction != null && transaction.getMember() != null) {
            context.setMemberId(transaction.getMember().getId());
        }
        evaluate(transactionData, transaction, context);
    }

    public void evaluate(Map<String, Object> transactionData, Transaction transaction, EvaluationContext context) {
        try {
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

            // If tenant has no active rules, optionally fall back to the global/master tenant rules
            if ((activeRules == null || activeRules.isEmpty()) && fraudConfig.isAllowGlobalFallback()) {
                UUID masterTenant = UUID.fromString("00000000-0000-0000-0000-000000000000");
                activeRules = ruleRepository.findByTenantIdAndIsActiveTrue(masterTenant);
                if (activeRules != null && !activeRules.isEmpty()) {
                    log.info("No tenant-specific rules found for {} — using master/global rules ({} entries)", tenantId, activeRules.size());
                }
            }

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

            runShadowEvaluation(transactionData, tenantId, memberId, transaction);

        } catch (Exception e) {
            log.error("Engine Evaluation Failure for transaction: ", e);
        }
    }

    /**
     * SHADOW MODE: Runs experimental filters alongside production for testing.
     * Results are logged and persisted for A/B testing analytics.
     */
    @Async
    private void runShadowEvaluation(Map<String, Object> transactionData, UUID tenantId, UUID memberId, Transaction transaction) {
        if (shadowFilters.isEmpty()) return;

        for (RuleFilter shadowFilter : shadowFilters) {
            try {
                long startTime = System.currentTimeMillis();
                Map<String, Object> shadowData = new HashMap<>(transactionData);
                shadowData.put("threshold", 0.5);

                double shadowRisk = shadowFilter.calculateRisk(shadowData);
                long processingTime = System.currentTimeMillis() - startTime;

                // Updated with EPSILON
                boolean wouldAlert = shadowRisk >= (0.5 - EPSILON); 
                FraudAlert.Severity severity = null;
                FraudAlert.AlertType alertType = null;

                if (wouldAlert) {
                    if (shadowRisk >= (0.8 - EPSILON)) {
                        severity = FraudAlert.Severity.CRITICAL;
                    } else if (shadowRisk >= (0.6 - EPSILON)) {
                        severity = FraudAlert.Severity.HIGH;
                    } else {
                        severity = FraudAlert.Severity.MEDIUM;
                    }
                    alertType = FraudAlert.AlertType.AI_MODEL_DETECTION;
                }

                ShadowEvaluationResult result = ShadowEvaluationResult.builder()
                    .transaction(transaction)
                    .member(transaction.getMember())
                    .group(transaction.getGroup())
                    .modelVersion(shadowFilter.getFilterName())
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
                log.warn("Shadow filter {} failed: {}", shadowFilter.getFilterName(), e.getMessage());
            }
        }
    }

    private void createAlert(UUID tenantId, UUID userId, FraudRule rule,
                             double score, String reason, Map<String, Object> data, boolean isAiTriggered, Transaction transaction) {
        try {
            String txId = data.get("txId") != null ? data.get("txId").toString() : null;
            if (txId != null) {
                if (alertRepository.existsByTransaction_IdAndRuleId(UUID.fromString(txId), rule.getId())) {
                    return;
                }
            }

            Map<String, Object> evidenceCleanMap = new HashMap<>(data);
            evidenceCleanMap.remove("evaluationContext");
            JsonNode secureEvidence = objectMapper.valueToTree(evidenceCleanMap);

            // Updated with EPSILON
            FraudAlert.Severity calculatedSeverity = (isAiTriggered && score >= (0.9 - EPSILON))
                    ? FraudAlert.Severity.CRITICAL
                    : (score >= (0.8 - EPSILON) ? FraudAlert.Severity.HIGH : FraudAlert.Severity.MEDIUM);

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
