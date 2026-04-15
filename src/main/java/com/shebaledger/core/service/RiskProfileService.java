package com.shebaledger.fraud_detection.service;

import com.shebaledger.fraud_detection.client.IdentityServiceClient;
import com.shebaledger.fraud_detection.entity.RiskProfile;
import com.shebaledger.fraud_detection.repository.RiskProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * RiskProfileService
 * NEW: Manages the lifecycle of a member's risk state.
 * Fixes the "Enforcement Disconnect" by notifying the Identity service of suspensions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RiskProfileService {

    private final RiskProfileRepository riskProfileRepository;
    private final IdentityServiceClient identityServiceClient;

    /**
     * Updates the member's risk score and enforces account locks if thresholds are met.
     */
    @Transactional
    public void updateMemberRisk(UUID userId, UUID tenantId, double scoreIncrease) {
        RiskProfile profile = riskProfileRepository.findByUserId(userId)
                .orElseGet(() -> RiskProfile.builder()
                        .userId(userId)
                        .tenantId(tenantId)
                        .currentRiskScore(0.0)
                        .status("LOW_RISK")
                        .build());

        // Aggregate score (capped at 1.0)
        double newScore = Math.min(1.0, profile.getCurrentRiskScore() + scoreIncrease);
        profile.setCurrentRiskScore(newScore);
        profile.setLastRiskAssessment(LocalDateTime.now());

        // Logic for state transitions
        if (newScore >= 0.85 && !"SUSPENDED".equals(profile.getStatus())) {
            profile.setStatus("SUSPENDED");
            triggerRemoteSuspension(userId, newScore);
        } else if (newScore >= 0.5 && !"SUSPENDED".equals(profile.getStatus())) {
            profile.setStatus("HIGH_RISK");
        }

        riskProfileRepository.save(profile);
    }

    private void triggerRemoteSuspension(UUID userId, double score) {
        try {
            log.warn("Enforcing Remote Suspension for User {} | Risk Score: {}", userId, score);
            identityServiceClient.suspendUser(userId, Map.of(
                "reason", "Automated Fraud Detection Suspension",
                "riskScore", String.valueOf(score)
            ));
        } catch (Exception e) {
            log.error("Failed to notify Identity Service for user suspension {}: {}", userId, e.getMessage());
            // In a production environment, this should be retried via a Message Broker (Kafka/RabbitMQ)
        }
    }
}
