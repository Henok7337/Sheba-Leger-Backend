package com.shebaledger.core.service.fraud;

import com.shebaledger.core.engine.fraud.BenfordLawFilter;
import com.shebaledger.core.engine.fraud.EvaluationContext;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.FraudRuleRepository;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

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
    private final FraudRuleRepository ruleRepository;
    private final TransactionRepository transactionRepository;
    private final VSLAGroupRepository groupRepository;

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
        
        // Fetch last 250 transactions for the group (sample size for Benford analysis)
        List<Transaction> transactions = transactionRepository.findTop250ByGroup_IdOrderByCreatedAtDesc(groupId);
        
        if (transactions.size() < 10) {
            log.debug("[BENFORD] Insufficient transactions ({}) for analysis in group {}", 
                transactions.size(), groupId);
            return;
        }
        
        // BUILD OPTIMIZATION: Create EvaluationContext with pre-fetched data
        // This allows BenfordLawFilter to use cached data instead of re-querying the database 250 times
        EvaluationContext context = new EvaluationContext();
        context.putGroupTransactionHistory(groupId, new java.util.ArrayList<>(transactions));
        
        // Run Benford analysis on each transaction using the context
        for (Transaction tx : transactions) {
            try {
                // Use evaluateWithContext to pass pre-fetched data, avoiding 250 duplicate DB queries
                FraudAssessment assessment = benfordFilter.evaluateWithContext(tx, benfordRule, context);
                
                // Only alert if threshold is exceeded
                if (assessment.getRiskScore() >= benfordRule.getThresholdValue().doubleValue()) {
                    log.warn("[BENFORD] Anomaly detected in group {}, transaction {}: score {}",
                        groupId, tx.getId(), assessment.getRiskScore());
                    // FraudEngineService will handle alert creation via the fraud analysis pipeline
                }
            } catch (Exception ex) {
                log.error("[BENFORD] Analysis failed for transaction {}: {}", 
                    tx.getId(), ex.getMessage());
            }
        }
    }
}
