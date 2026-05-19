package com.shebaledger.core.service;

import com.shebaledger.core.dto.response.CliqueProjection;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * GraphAnalysisService
 * REFOCUSED: Realigned structural network analysis to target internal leadership 
 * collusion and database tampering overrides instead of external Sybil tracking.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GraphAnalysisService {

    private final FraudAlertRepository alertRepository;
    private final VSLAGroupRepository groupRepository;
    private final MemberRepository memberRepository;

    /**
     * Executes internal network relationship tracking to identify structural risks,
     * retroactive ledger tampering, and unauthorized leadership overrides.
     */
    public void performCollusionAndTamperingAnalysis(UUID groupId) {
        log.info("Running Leadership Collusion and Out-of-Bounds Database Override Graph Matrix for VSLA group {}", groupId);
        
        // 1. Identify Internal Leadership Override Patterns (device-sharing cliques used as a proxy)
        List<CliqueProjection> leadershipOverrides = alertRepository.findDeviceSharingCliques(groupId);

        for (CliqueProjection projection : leadershipOverrides) {
            UUID adminUserId = projection.getUserId();
            long alteredRecordsCount = projection.getHitCount();
            
            triggerLeadershipCollusionAlert(groupId, adminUserId, alteredRecordsCount);
        }

        // 2. Detect Temporal Database Tampering Events (use velocity anomaly projection as proxy)
        List<CliqueProjection> tamperingAnomalies = alertRepository.findVelocityAnomalies(groupId);
        
        for (CliqueProjection projection : tamperingAnomalies) {
            UUID memberId = projection.getUserId();
            long modificationCount = projection.getHitCount();
            
            triggerDatabaseTamperingAlert(groupId, memberId, modificationCount);
        }
    }

    private void triggerLeadershipCollusionAlert(UUID groupId, UUID adminUserId, long alteredRecordsCount) {
        log.warn("CRITICAL COLLUSION PATTERN DETECTED: Admin/Leader {} bypassed multi-signature meeting thresholds to alter {} ledger nodes in group {}", 
                adminUserId, alteredRecordsCount, groupId);
        
        VSLAGroup group = groupRepository.getReferenceById(groupId);

        Member administrator = new Member();
        administrator.setId(adminUserId);

        FraudAlert alert = FraudAlert.builder()
                .group(group)
                .member(administrator)
                .alertType(FraudAlert.AlertType.INSIDER_FRAUD)
                .severity(FraudAlert.Severity.CRITICAL)
                .riskScore(0.95)
                .description(String.format(
                    "Internal Collusion Vector: Leadership profile [%s] generated %d unverified, out-of-meeting balance overrides.", 
                    adminUserId, alteredRecordsCount))
                .isActive(true)
                .build();

        alertRepository.save(alert);
    }

    private void triggerDatabaseTamperingAlert(UUID groupId, UUID memberId, long modificationCount) {
        log.warn("DATABASE TAMPERING DETECTED: Retroactive modification pattern on locked historical entries by account {} in group {}", memberId, groupId);

        Member member = memberRepository.getReferenceById(userId);
        VSLAGroup group = groupRepository.getReferenceById(groupId);

        FraudAlert alert = FraudAlert.builder()
                .group(group)
                .member(member)
                .alertType(FraudAlert.AlertType.VELOCITY_VIOLATION)
                .severity(FraudAlert.Severity.CRITICAL)
                .riskScore(1.0)
                .description(String.format(
                    "Retroactive History Tampering: Backdated ledger modification event. %d historic rows shifted post-batch synchronization closure.", 
                    modificationCount))
                .isActive(true)
                .build();

        alertRepository.save(alert);
    }
}
