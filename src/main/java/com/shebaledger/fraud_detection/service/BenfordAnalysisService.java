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
import java.util.stream.Collectors;

/**
 * BenfordAnalysisService
 * SCHEDULED: Runs Benford's Law analysis asynchronously once per night.
 * 
 * Benford's Law is a statistical model that detects anomalies in digit distributions.
 * This service is designed to run in a scheduled job, NOT during real-time sync.
 * 
 * Real-time Benford checks would require fetching 250+ transactions per member *per transaction*
 * in a batch sync, leading to database meltdown. Instead, we do one comprehensive analysis
 * per group per night.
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
     */
    @Transactional
    public void runNightlyBenfordAnalysis() {
        log.info("[SCHEDULER] Starting nightly Benford's Law analysis for all groups");
        
        List<VSLAGroup> allGroups = groupRepository.findAll();
        
        for (VSLAGroup group : allGroups) {
            try {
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
        Map<String, Object> payload = fraudDataMapper.enrichWithRule(batchPayload, benfordRule.getThresholdValue().doubleValue());
        double riskScore = benfordFilter.calculateRisk(payload);
        
        FraudAssessment assessment = FraudAssessment.builder()
            .riskScore(riskScore)
            .reason(benfordFilter.getReason())
            .filterName(benfordFilter.getFilterName())
            .build();

        // If the dataset is anomalous, flag the GROUP (not a single transaction)
        if (assessment.getRiskScore() >= benfordRule.getThresholdValue().doubleValue()) {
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
