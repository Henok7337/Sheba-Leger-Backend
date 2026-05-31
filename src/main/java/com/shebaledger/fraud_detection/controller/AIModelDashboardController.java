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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Provides visibility into the XGBoost model health, the human-review uncertainty queue,
 * and the active-learning feedback loop.
 *
 * All endpoints require NGO_ADMIN or SUPER_ADMIN — these are compliance-sensitive
 * operations that must not be accessible to ordinary members or secretaries.
 */
@RestController
@RequestMapping({"/v1/fraud/ai-status", "/api/v1/fraud/ai-status"})
@RequiredArgsConstructor
public class AIModelDashboardController {

    private final XGBoostModelService modelService;
    private final FraudFeedbackService feedbackService;
    private final FraudAlertRepository alertRepository;

    /** Returns the live health and configuration of the XGBoost fraud model. */
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<Map<String, Object>> getModelStatus() {
        boolean isReady = modelService.isModelLoaded();
        Map<String, Object> status = new HashMap<>();
        status.put("modelName",            "Sheba_XGBoost_v1");
        status.put("status",               isReady ? "ACTIVE" : "ERROR");
        status.put("modelVersion",         modelService.getModelVersion());
        status.put("fraudThreshold",       isReady ? modelService.getThreshold() : 0.80);
        status.put("uncertaintyLowerBound",0.40);
        status.put("engineCompatibility",  "Sheba-Ledger-Core-V1");
        return ResponseEntity.ok(status);
    }

    /**
     * Returns the paginated list of alerts awaiting human review.
     * These are alerts where {@code confirmed_fraud IS NULL AND is_active = true} —
     * including both AI-uncertain predictions and unreviewed heuristic alerts.
     * NGO admins use this screen to confirm or dismiss each alert, which in turn
     * trains the model over time.
     */
    @Transactional(Transactional.TxType.SUPPORTS)
    @GetMapping("/uncertainty-queue")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<Map<String, Object>> getUncertaintyQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Pageable pageable = PageRequest.of(page, size);
        Page<FraudAlertRepository.FraudAlertSummaryView> pendingAlerts =
            alertRepository.findPendingReviewAlertSummaries(pageable);

        List<FraudAlertResponse> responses = pendingAlerts.getContent().stream()
            .map(this::mapSummaryToResponse)
            .toList();

        Map<String, Object> result = new HashMap<>();
        result.put("alerts",        responses);
        result.put("totalElements", pendingAlerts.getTotalElements());
        result.put("totalPages",    pendingAlerts.getTotalPages());
        result.put("currentPage",   page);
        result.put("size",          size);
        return ResponseEntity.ok(result);
    }

    /**
     * Submits a human decision on whether an alert represents real fraud.
     * The reviewer identity is taken from the authenticated JWT — not from a request
     * parameter — so the audit trail cannot be forged.
     * Confirmed fraud or false-positive labels are fed back into the XGBoost
     * incremental learning buffer and used in the next retraining cycle.
     */
    @PostMapping("/feedback/{alertId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<Map<String, Object>> submitFeedback(
            @PathVariable UUID alertId,
            @RequestParam Boolean confirmedFraud,
            @RequestParam String feedbackNote,
            @AuthenticationPrincipal Jwt jwt) {

        String reviewerId = jwt.getSubject();
        try {
            feedbackService.recordFeedback(alertId, reviewerId, confirmedFraud, feedbackNote);

            Map<String, Object> result = new HashMap<>();
            result.put("success",    true);
            result.put("message",    "Feedback recorded successfully");
            result.put("alertId",    alertId);
            result.put("reviewerId", reviewerId);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> error = new HashMap<>();
            error.put("success", false);
            error.put("message", "Failed to record feedback: " + e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Returns aggregate statistics on the active-learning feedback loop:
     * how many alerts exist, how many have been reviewed, and the confirmed
     * fraud rate — useful for measuring model accuracy over time.
     */
    @GetMapping("/performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<Map<String, Object>> getModelPerformance() {
        long totalAlerts    = alertRepository.count();
        long pendingReview  = alertRepository.countByConfirmedFraudIsNullAndIsActiveTrue();
        long totalFeedback  = Math.max(0, totalAlerts - pendingReview);
        long confirmedFraud = alertRepository.countByConfirmedFraudIsTrueAndIsActiveTrue();

        Map<String, Object> performance = new HashMap<>();
        performance.put("totalAlerts",        totalAlerts);
        performance.put("feedbackProvided",   totalFeedback);
        performance.put("confirmedFraudRate", totalFeedback > 0 ? (double) confirmedFraud / totalFeedback : 0.0);
        performance.put("pendingReview",      pendingReview);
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
        if (value == null) return null;
        if (value instanceof UUID uuid) return uuid;
        if (value instanceof byte[] bytes && bytes.length == 16) {
            long msb = 0, lsb = 0;
            for (int i = 0;  i < 8;  i++) msb = (msb << 8) | (bytes[i] & 0xff);
            for (int i = 8;  i < 16; i++) lsb = (lsb << 8) | (bytes[i] & 0xff);
            return new UUID(msb, lsb);
        }
        return UUID.fromString(String.valueOf(value));
    }

    private Instant toInstant(Object value) {
        if (value == null) return null;
        if (value instanceof Instant instant) return instant;
        if (value instanceof java.sql.Timestamp ts) return ts.toInstant();
        return Instant.parse(String.valueOf(value));
    }
}
