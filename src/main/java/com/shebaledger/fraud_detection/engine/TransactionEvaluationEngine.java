package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.FraudRuleRepository;
import static com.shebaledger.core.repository.FraudRuleRepository.GLOBAL_TENANT_ID;
import com.shebaledger.core.service.XGBoostModelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Runs all active RuleFilters against a transaction after it has been persisted.
 *
 * <p>Evaluation flow per transaction:
 * <ol>
 *   <li>Load active FraudRules for the group's tenant.</li>
 *   <li>For each rule, find the filter that supports its category.</li>
 *   <li>Call {@code filter.calculateRisk(enrichedPayload)} — thread-safe, returns FraudAssessment.</li>
 *   <li>Apply threshold: 0.8 for XGBoost, 0.3 for uncertain AI, 0.6 for all others.</li>
 *   <li>Persist a FraudAlert with full FK references when threshold is exceeded.</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionEvaluationEngine {

    private final List<RuleFilter> registeredFilters;
    private final FraudRuleRepository ruleRepository;
    private final FraudAlertRepository alertRepository;
    private final ObjectProvider<XGBoostModelService> modelServiceProvider;

    public void evaluate(Map<String, Object> transactionData, Transaction transaction) {
        if (transaction == null || transaction.getGroup() == null || transaction.getMember() == null) {
            log.warn("TransactionEvaluationEngine: null transaction or missing relationships — skipping.");
            return;
        }

        UUID tenantId = transaction.getGroup().getId();
        UUID memberId = transaction.getMember().getId();

        log.info("AI & heuristic evaluation for member {} in group {}", memberId, tenantId);

        List<FraudRule> activeRules = ruleRepository.findActiveRulesForTenant(
                tenantId, FraudRuleRepository.GLOBAL_TENANT_ID);
        if (activeRules.isEmpty()) {
            log.debug("No active fraud rules for tenant {} — skipping advanced evaluation.", tenantId);
            return;
        }

        for (FraudRule rule : activeRules) {
            Map<String, Object> enrichedData = new HashMap<>(transactionData);
            enrichedData.put("threshold", rule.getThresholdValue().doubleValue());

            for (RuleFilter filter : registeredFilters) {
                if (!filter.supports(rule.getCategory())) continue;

                FraudAssessment assessment = filter.calculateRisk(enrichedData);

                boolean isXgboost = filter instanceof XGBoostFilter;
                double threshold;
                if (assessment.isUncertain()) {
                    threshold = 0.3; // uncertain prediction → lower bar, route to human review
                } else if (isXgboost) {
                    // Use the live threshold from the model service — updated after each retrain
                    XGBoostModelService svc = modelServiceProvider.getIfAvailable();
                    threshold = svc != null ? svc.getThreshold() : 0.8;
                } else {
                    threshold = 0.6;
                }

                if (assessment.getRiskScore() >= threshold) {
                    createAlert(transaction, rule, assessment, isXgboost);
                }
            }
        }
    }

    private void createAlert(Transaction transaction, FraudRule rule,
                             FraudAssessment assessment, boolean isAiTriggered) {
        try {
            // Prevent duplicate alerts for the same transaction + rule combination
            if (alertRepository.existsByTransaction_IdAndRuleId(transaction.getId(), rule.getId())) {
                log.debug("Duplicate alert suppressed for transaction {} and rule {}", transaction.getId(), rule.getRuleName());
                return;
            }

            double score = assessment.getRiskScore();
            FraudAlert.Severity severity;
            if (isAiTriggered && score >= 0.9) {
                severity = FraudAlert.Severity.CRITICAL;
            } else if (score >= 0.8) {
                severity = FraudAlert.Severity.HIGH;
            } else if (score >= 0.6) {
                severity = FraudAlert.Severity.MEDIUM;
            } else {
                severity = FraudAlert.Severity.LOW;
            }

            FraudAlert.AlertType alertType = switch (rule.getCategory()) {
                case BENFORD    -> FraudAlert.AlertType.INSIDER_FRAUD;
                case INTEGRITY  -> FraudAlert.AlertType.ACCOUNT_TAKEOVER_RISK;
                case COLLUSION  -> FraudAlert.AlertType.INSIDER_FRAUD;
                case LIMIT      -> FraudAlert.AlertType.UNUSUAL_WITHDRAWAL;
                default         -> FraudAlert.AlertType.AI_MODEL_DETECTION;
            };

            String description = assessment.getReason() != null && !assessment.getReason().isBlank()
                    ? assessment.getReason()
                    : "Fraud rule triggered: " + rule.getRuleName();

            FraudAlert alert = FraudAlert.builder()
                    .member(transaction.getMember())
                    .group(transaction.getGroup())
                    .transaction(transaction)
                    .ruleId(rule.getId())
                    .alertType(alertType)
                    .severity(severity)
                    .riskScore(score)
                    .description(description)
                    .justification(assessment.getFilterName() + ": " + description)
                    .evidenceData(assessment.getEvidenceData())
                    .isActive(true)
                    .build();

            alertRepository.save(alert);
            log.warn("FRAUD ALERT [{}][{}] rule='{}' score={} member={} group={}",
                severity, alertType, rule.getRuleName(), String.format("%.3f", score),
                transaction.getMember().getId(), transaction.getGroup().getId());

        } catch (DataIntegrityViolationException e) {
            log.debug("Duplicate alert constraint for transaction {} rule {}", transaction.getId(), rule.getRuleName());
        } catch (Exception e) {
            log.error("Failed to persist fraud alert for transaction {}: {}", transaction.getId(), e.getMessage());
        }
    }
}
