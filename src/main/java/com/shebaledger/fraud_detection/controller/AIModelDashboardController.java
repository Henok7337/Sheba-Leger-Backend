package com.shebaledger.fraud_detection.controller;

import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.repository.FraudAlertRepository;
import com.shebaledger.core.service.FraudFeedbackService;
import com.shebaledger.core.service.XGBoostModelService;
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
import java.util.stream.Collectors;

/**
 * AIModelDashboardController
 * Provides visibility into the health of the Sheba Ledger AI.
 * INTEGRATED: Mapped to Core Server package and service structure.
 */
@RestController
@RequestMapping("/api/v1/fraud/ai-status")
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
    @GetMapping("/uncertainty-queue")
    public ResponseEntity<Map<String, Object>> getUncertaintyQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<FraudAlert> uncertainAlerts = alertRepository.findByConfirmedFraudIsNullAndIsActiveTrue(pageable);

        List<FraudAlertResponse> responses = uncertainAlerts.getContent().stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());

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

        // Get feedback statistics
        long totalFeedback = alertRepository.count() - alertRepository.findByConfirmedFraudIsNullAndIsActiveTrue().size();
        long confirmedFraud = alertRepository.findByConfirmedFraudIsNullAndIsActiveTrue().stream()
            .filter(alert -> Boolean.TRUE.equals(alert.getConfirmedFraud()))
            .count();

        performance.put("totalAlerts", alertRepository.count());
        performance.put("feedbackProvided", totalFeedback);
        performance.put("confirmedFraudRate", totalFeedback > 0 ? (double) confirmedFraud / totalFeedback : 0.0);
        performance.put("pendingReview", alertRepository.findByConfirmedFraudIsNullAndIsActiveTrue().size());

        return ResponseEntity.ok(performance);
    }

    private FraudAlertResponse mapToResponse(FraudAlert alert) {
        return FraudAlertResponse.builder()
            .alertId(alert.getAlertId())
            .memberId(alert.getMember() != null ? alert.getMember().getId() : null)
            .groupId(alert.getGroup() != null ? alert.getGroup().getId() : null)
            .severity(alert.getSeverity().name())
            .alertType(alert.getAlertType().name())
            .description(alert.getDescription())
            .memberName(alert.getMember() != null ? alert.getMember().getFullName() : null)
            .resolvedBy(alert.getResolvedBy())
            .resolutionNote(alert.getResolutionNote())
            .isActive(alert.getIsActive())
            .resolvedAt(alert.getResolvedAt())
            .createdAt(alert.getCreatedAt())
            .build();
    }
}
