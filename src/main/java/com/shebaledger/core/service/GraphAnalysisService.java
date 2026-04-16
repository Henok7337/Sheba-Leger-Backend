package com.shebaledger.fraud_detection.service;

import com.shebaledger.fraud_detection.dto.projection.CliqueProjection;
import com.shebaledger.fraud_detection.entity.FraudAlert;
import com.shebaledger.fraud_detection.repository.FraudAlertRepository;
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

    public void performCliqueAnalysis(UUID tenantId) {
        log.info("Running Technical Clique & Temporal Analysis for VSLA: {}", tenantId);
        
        // 1. Detect Device Sharing
        // FIX: Now using type-safe CliqueProjection interface
        List<CliqueProjection> sharedDevices = alertRepository.findDeviceSharingCliques(tenantId);

        for (CliqueProjection projection : sharedDevices) {
            String deviceId = projection.getDeviceId();
            long uniqueUsers = projection.getHitCount();
            
            triggerCliqueAlert(tenantId, deviceId, uniqueUsers);
        }

        // 2. Detect Temporal Anomalies
        // FIX: Now using type-safe CliqueProjection interface
        List<CliqueProjection> velocityAnomalies = alertRepository.findVelocityAnomalies(tenantId);
        
        for (CliqueProjection projection : velocityAnomalies) {
            UUID userId = projection.getUserId();
            long alertCount = projection.getHitCount();
            
            triggerVelocityAnomalyAlert(tenantId, userId, alertCount);
        }
    }

    private void triggerCliqueAlert(UUID tenantId, String deviceId, long userCount) {
        log.warn("CLIQUE DETECTED: Device {} shared by {} users in tenant {}", deviceId, userCount, tenantId);
        
        FraudAlert alert = FraudAlert.builder()
                .tenantId(tenantId)
                .alertType("TECHNICAL_CLIQUE_DETECTED")
                .severity("CRITICAL")
                .riskScore(1.0) // Mandatory non-nullable field
                .alertDetails(String.format(
                    "Technical Clique: Device ID [%s] was used by %d different users in a short window.", 
                    deviceId, userCount))
                .status("OPEN")
                .build();

        alertRepository.save(alert);
    }

    private void triggerVelocityAnomalyAlert(UUID tenantId, UUID userId, long count) {
        log.warn("TEMPORAL ANOMALY: User {} generated {} alerts in tenant {}", userId, count, tenantId);

        FraudAlert alert = FraudAlert.builder()
                .tenantId(tenantId)
                .userId(userId)
                .alertType("TEMPORAL_VELOCITY_ANOMALY")
                .severity("HIGH")
                .riskScore(0.85) // Mandatory non-nullable field
                .alertDetails(String.format(
                    "Rapid-fire security events detected. User generated %d alerts in under 1 minute.", 
                    count))
                .status("OPEN")
                .build();

        alertRepository.save(alert);
    }
}
