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
 * FIXED: Updated to consume CliqueProjection for type-safe native query results.
 * Eliminates ClassCastExceptions and brittle array-index access.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GraphAnalysisService {

    private final FraudAlertRepository alertRepository;
    private final VSLAGroupRepository groupRepository;
    private final MemberRepository memberRepository;

    public void performCliqueAnalysis(UUID groupId) {
        log.info("Running Technical Clique & Temporal Analysis for VSLA group {}", groupId);
        
        // 1. Detect Device Sharing
        // FIX: Now using type-safe CliqueProjection interface
        List<CliqueProjection> sharedDevices = alertRepository.findDeviceSharingCliques(groupId);

        for (CliqueProjection projection : sharedDevices) {
            String deviceId = projection.getDeviceId();
            long uniqueUsers = projection.getHitCount();
            
            triggerCliqueAlert(groupId, deviceId, uniqueUsers);
        }

        // 2. Detect Temporal Anomalies
        // FIX: Now using type-safe CliqueProjection interface
        List<CliqueProjection> velocityAnomalies = alertRepository.findVelocityAnomalies(groupId);
        
        for (CliqueProjection projection : velocityAnomalies) {
            UUID userId = projection.getUserId();
            long alertCount = projection.getHitCount();
            
            triggerVelocityAnomalyAlert(groupId, userId, alertCount);
        }
    }

    private void triggerCliqueAlert(UUID groupId, String deviceId, long userCount) {
        log.warn("CLIQUE DETECTED: Device {} shared by {} users in group {}", deviceId, userCount, groupId);
        
        VSLAGroup group = groupRepository.getReferenceById(groupId);

        FraudAlert alert = FraudAlert.builder()
                .group(group)
                .alertType(FraudAlert.AlertType.INSIDER_FRAUD)
                .severity(FraudAlert.Severity.CRITICAL)
                .riskScore(1.0)
                .description(String.format(
                    "Technical Clique: Device ID [%s] was used by %d different users in a short window.", 
                    deviceId, userCount))
                .isActive(true)
                .build();

        alertRepository.save(alert);
    }

    private void triggerVelocityAnomalyAlert(UUID groupId, UUID userId, long count) {
        log.warn("TEMPORAL ANOMALY: User {} generated {} alerts in group {}", userId, count, groupId);

        Member member = memberRepository.getReferenceById(userId);
        VSLAGroup group = groupRepository.getReferenceById(groupId);

        FraudAlert alert = FraudAlert.builder()
                .group(group)
                .member(member)
                .alertType(FraudAlert.AlertType.VELOCITY_VIOLATION)
                .severity(FraudAlert.Severity.HIGH)
                .riskScore(0.85)
                .description(String.format(
                    "Rapid-fire security events detected. User generated %d alerts in under 1 minute.", 
                    count))
                .isActive(true)
                .build();

        alertRepository.save(alert);
    }
}
