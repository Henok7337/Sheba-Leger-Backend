package com.shebaledger.fraud_detection.service;

import com.shebaledger.fraud_detection.engine.BenfordLawFilter;
import com.shebaledger.fraud_detection.engine.FraudDataMapper;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.FraudRuleRepository;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * BenfordAnalysisService
 * SCHEDULED: Runs Benford's Law analysis asynchronously once per night.
 * * Benford's Law is a statistical model that detects anomalies in digit distributions.
 * This service is designed to run in a scheduled job, NOT during real-time sync.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BenfordAnalysisService {
    
    private final BenfordLawFilter benfordFilter;
    private final FraudDataMapper fraudDataMapper;
    private final FraudRuleRepository ruleRepository;
    private final TransactionRepository transactionRepository;
    private final VSLAGroupRepository groupRepository;
    private final FraudAlertRepository fraudAlertRepository;

    /**
     * Runs Benford's Law analysis for all groups.
     * Called once per night by ScheduledJobs.
     * REMOVED class-level @Transactional to prevent sweeping connection pool lockouts.
     */
    public void runNightlyBenfordAnalysis() {
        log.info("[SCHEDULER] Starting nightly Benford's Law analysis for all groups");
        
        List<VSLAGroup> allGroups = groupRepository.findAll();
        
        for (VSLAGroup group : allGroups) {
            try {
                // Each group execution encapsulates its own transactional data context safely
                runBenfordAnalysisForGroup(group.getId());
            } catch (Exception ex) {
                log.error("[BENFORD] Analysis failed for group {}: {}", group.getId(), ex.getMessage(), ex);
            }
        }
        
        log.info("[SCHEDULER] Nightly Benford's Law analysis complete");
    }

    /**
     * Analyzes all transactions for a specific VSLA group using Benford's Law.
     * This is run in batch once per night, not per transaction.
     */
    @Transactional
    public void runBenfordAnalysisForGroup(java.util.UUID groupId) {
        Optional<VSLAGroup> groupOpt = groupRepository.findById(groupId);
        if (groupOpt.isEmpty()) return;
        
        VSLAGroup group = groupOpt.get();
        log.debug("[BENFORD] Analyzing group: {}", group.getGroupName());
        
        // Fetch Benford rule for this group
        List<FraudRule> benfordRules = ruleRepository.findByRuleNameAndTenantId(
            "BENFORD_LAW", groupId
        );
        
        if (benfordRules.isEmpty()) {
            log.debug("[BENFORD] No Benford rule configured for group {}", groupId);
            return;
        }
        
        FraudRule benfordRule = benfordRules.get(0);
        
        // Fetch last 250 transactions for the group ONCE (sample size for Benford analysis)
        List<Transaction> transactions = transactionRepository.findTop250ByGroup_IdOrderByCreatedAtDesc(groupId);
        
        if (transactions.size() < 100) {
            log.debug("[BENFORD] Insufficient transactions ({}) for analysis in group {}", 
                transactions.size(), groupId);
            return;
        }
        
        // Extract amounts for batch analysis
        Map<String, Object> batchPayload = fraudDataMapper.mapTransactionBatch(transactions);
        
        // Use standardized calculateRisk with Map payload
        double thresholdVal = benfordRule.getThresholdValue() != null ? benfordRule.getThresholdValue().doubleValue() : 0.45;
        Map<String, Object> payload = fraudDataMapper.enrichWithRule(batchPayload, thresholdVal);
        
        double riskScore = benfordFilter.calculateRisk(payload);
        
        // Contextually derive explanation message instead of calling mutable stateful shared getters
        String evaluationReason = riskScore >= thresholdVal 
            ? String.format("Benford distribution variance detected anomaly threshold deviation. Score: %.4f", riskScore)
            : "Transaction amount distribution matches standard statistical distributions.";

        FraudAssessment assessment = FraudAssessment.builder()
            .riskScore(riskScore)
            .reason(evaluationReason)
            .filterName("BenfordLawFilter")
            .build();

        // If the dataset is anomalous, flag the GROUP (not a single transaction)
        if (assessment.getRiskScore() >= thresholdVal) {
            log.warn("[BENFORD] Anomaly detected in group {}: score {}", groupId, assessment.getRiskScore());
            
            FraudAlert alert = FraudAlert.builder()
                .group(group)
                .alertType(FraudAlert.AlertType.INSIDER_FRAUD)
                .severity(FraudAlert.Severity.HIGH)
                .riskScore(assessment.getRiskScore())
                .description(assessment.getReason())
                .justification(assessment.getFilterName() + " justification: " + assessment.getReason())
                .isActive(true)
                .build();
                
            fraudAlertRepository.save(alert);
            log.info("[BENFORD] Alert saved for group {}", groupId);
        }
    }
}
