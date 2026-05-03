package com.shebaledger.fraud_detection.controller;

import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.service.FraudFeedbackService;
import com.shebaledger.core.service.XGBoostModelService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.time.Instant;

/**
 * AIModelDashboardController
 * Provides visibility into the health of the Sheba Ledger AI.
 * INTEGRATED: Mapped to Core Server package and service structure.
 */
@RestController
@RequestMapping("/v1/fraud/ai-status")
@RequiredArgsConstructor
public class AIModelDashboardController {

    private final XGBoostModelService modelService;
    private final FraudFeedbackService feedbackService;
    private final FraudAlertRepository alertRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getModelStatus() {
        Map<String, Object> status = new HashMap<>();
        
        // Logic to check if the booster is initialized
        boolean isReady = modelService.isModelLoaded(); 
        
        status.put("modelName", "Sheba_XGBoost_v1");
        status.put("status", isReady ? "ACTIVE" : "ERROR");
        status.put("version", "2026.04.14");
        status.put("threshold", 0.80);
        status.put("engineCompatibility", "Sheba-Ledger-Core-V1");
        
        return ResponseEntity.ok(status);
    }

    /**
     * Get uncertain predictions that need human review.
     * Returns alerts where AI was uncertain and requires feedback.
     */
    @Transactional(Transactional.TxType.SUPPORTS)
    @GetMapping("/uncertainty-queue")
    public ResponseEntity<Map<String, Object>> getUncertaintyQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<FraudAlertRepository.FraudAlertSummaryView> uncertainAlerts =
            alertRepository.findPendingReviewAlertSummaries(pageable);

        List<FraudAlertResponse> responses = uncertainAlerts.getContent().stream()
            .map(this::mapSummaryToResponse)
            .toList();

        Map<String, Object> result = new HashMap<>();
        result.put("alerts", responses);
        result.put("totalElements", uncertainAlerts.getTotalElements());
        result.put("totalPages", uncertainAlerts.getTotalPages());
        result.put("currentPage", page);
        result.put("size", size);

        return ResponseEntity.ok(result);
    }

    /**
     * Submit feedback on an uncertain prediction.
     * This helps improve the model's accuracy over time.
     */
    @PostMapping("/feedback/{alertId}")
    public ResponseEntity<Map<String, Object>> submitFeedback(
            @PathVariable UUID alertId,
            @RequestParam Boolean confirmedFraud,
            @RequestParam String feedbackNote,
            @RequestParam String reviewerId) {

        try {
            feedbackService.recordFeedback(alertId, reviewerId, confirmedFraud, feedbackNote);

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("message", "Feedback recorded successfully");
            result.put("alertId", alertId);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to record feedback: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Get model performance statistics.
     */
    @GetMapping("/performance")
    public ResponseEntity<Map<String, Object>> getModelPerformance() {
        Map<String, Object> performance = new HashMap<>();

        long totalAlerts = alertRepository.count();
        long pendingReview = alertRepository.countByConfirmedFraudIsNullAndIsActiveTrue();
        long totalFeedback = Math.max(0, totalAlerts - pendingReview);
        long confirmedFraud = alertRepository.countByConfirmedFraudIsTrueAndIsActiveTrue();

        performance.put("totalAlerts", totalAlerts);
        performance.put("feedbackProvided", totalFeedback);
        performance.put("confirmedFraudRate", totalFeedback > 0 ? (double) confirmedFraud / totalFeedback : 0.0);
        performance.put("pendingReview", pendingReview);

        return ResponseEntity.ok(performance);
    }

    private FraudAlertResponse mapSummaryToResponse(FraudAlertRepository.FraudAlertSummaryView alert) {
        return FraudAlertResponse.builder()
            .alertId(toUuid(alert.getAlertId()))
            .memberId(toUuid(alert.getMemberId()))
            .groupId(toUuid(alert.getGroupId()))
            .severity(alert.getSeverity())
            .alertType(alert.getAlertType())
            .description(alert.getDescription())
            .memberName(alert.getMemberName())
            .resolvedBy(alert.getResolvedBy())
            .resolutionNote(alert.getResolutionNote())
            .isActive(Boolean.TRUE.equals(alert.getIsActive()))
            .resolvedAt(toInstant(alert.getResolvedAt()))
            .createdAt(toInstant(alert.getCreatedAt()))
            .build();
    }

    private UUID toUuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof byte[] bytes && bytes.length == 16) {
            long mostSigBits = 0;
            long leastSigBits = 0;
            for (int i = 0; i < 8; i++) {
                mostSigBits = (mostSigBits << 8) | (bytes[i] & 0xff);
            }
            for (int i = 8; i < 16; i++) {
                leastSigBits = (leastSigBits << 8) | (bytes[i] & 0xff);
            }
            return new UUID(mostSigBits, leastSigBits);
        }
        return UUID.fromString(String.valueOf(value));
    }

    private Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toInstant();
        }
        return Instant.parse(String.valueOf(value));
    }
}
