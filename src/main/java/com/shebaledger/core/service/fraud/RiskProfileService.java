package com.shebaledger.core.service.fraud;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.RiskProfile;
import com.shebaledger.core.repository.RiskProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RiskProfileService
 * NEW: Manages the lifecycle of a Member's risk profile.
 * Coordinates between detected alerts and actual account status (Active/Suspended).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskProfileService {

    private final RiskProfileRepository riskRepository;

    /**
     * Increments/Decrements the risk score for a member based on engine findings.
     * @param member The core Member entity.
     * @param scoreChange The amount to adjust the risk (e.g., +0.2 for a warning).
     * @param reason The justification for the change.
     */
    @Transactional
    public void adjustRisk(Member member, Double scoreChange, String reason) {
        RiskProfile profile = riskRepository.findByMemberId(member.getId())
                .orElseGet(() -> createDefaultProfile(member));

        double updatedScore = profile.getCurrentRiskScore() + scoreChange;
        
        // Clamp the score between 0.0 (Perfect) and 1.0 (Critical)
        profile.setCurrentRiskScore(Math.max(0.0, Math.min(1.0, updatedScore)));
        profile.setLastRiskAssessment(LocalDateTime.now());

        // EXECUTION LOGIC: 
        // If the score crosses the critical threshold (e.g., 0.85), suspend the account.
        if (profile.getCurrentRiskScore() >= 0.85 && !"SUSPENDED".equals(profile.getStatus())) {
            profile.setStatus("SUSPENDED");
            log.error("AUTO-LOCK: Member {} has been suspended. Reason: {}", member.getId(), reason);
            // TODO: Notify Identity Service to suspend user remotely
            // identityServiceClient.suspendUser(member.getId(), Map.of("reason", reason, "riskScore", profile.getCurrentRiskScore()));
        } else if (profile.getCurrentRiskScore() >= 0.5) {
            profile.setStatus("HIGH_RISK");
        } else {
            profile.setStatus("LOW_RISK");
        }

        riskRepository.save(profile);
    }

    private RiskProfile createDefaultProfile(Member member) {
        log.info("Creating initial security risk profile for Member: {}", member.getId());
        return RiskProfile.builder()
                .member(member)
                .tenantId(member.getGroup().getTenantId())
                .currentRiskScore(0.0)
                .status("LOW_RISK")
                .lastRiskAssessment(LocalDateTime.now())
                .build();
    }
}
