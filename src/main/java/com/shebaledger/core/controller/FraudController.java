package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.ResolveAlertRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.dto.response.FraudDashboardResponse;
import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.service.FraudFeedbackService;
import com.shebaledger.core.service.FraudService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST Controller providing administrative endpoints for operational fraud monitoring,
 * alert analysis, threat resolution, and malicious account isolation.
 */
@Slf4j
@RestController
@RequestMapping({"/api/v1/fraud", "/v1/fraud"})
@RequiredArgsConstructor
public class FraudController {

    private final FraudService fraudService;
    private final FraudFeedbackService fraudFeedbackService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<ApiResponse<FraudDashboardResponse>> getFraudDashboard() {
        log.info("Fetching real-time internal fraud indicators and critical metrics dashboard");
        FraudDashboardResponse dashboard = fraudService.getDashboard();
        return ResponseEntity.ok(ApiResponse.ok("Dashboard data retrieved successfully", dashboard));
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<ApiResponse<Page<FraudAlertResponse>>> getPaginatedAlerts(
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        log.info("Querying fraud alerts ledger with filters - Group: {}, Severity: {}, Active: {}", groupId, severity, active);
        Page<FraudAlertResponse> alerts = fraudService.getAlerts(groupId, severity, active, page, size);
        return ResponseEntity.ok(ApiResponse.ok("Alert records filtered successfully", alerts));
    }

    @GetMapping("/alerts/{alertId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<ApiResponse<FraudAlertResponse>> getAlertDetails(@PathVariable UUID alertId) {
        log.info("Retrieving comprehensive diagnostic evidence for fraud alert: {}", alertId);
        FraudAlertResponse alert = fraudService.getAlertById(alertId);
        return ResponseEntity.ok(ApiResponse.ok("Alert diagnostic details retrieved", alert));
    }

    @PatchMapping("/alerts/{alertId}/resolve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<FraudAlertResponse>> resolveFraudAlert(
            @PathVariable UUID alertId,
            @RequestBody ResolveAlertRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        log.info("Applying resolution action to threat alert: {}", alertId);
        FraudAlertResponse resolvedAlert = fraudService.resolveAlert(alertId, request.getResolutionNote(), jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Alert state updated and archived successfully", resolvedAlert));
    }

    @PatchMapping("/members/{memberId}/block")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> suspendMaliciousMember(
            @PathVariable UUID memberId,
            @RequestParam(defaultValue = "Manual block by admin") String reason,
            @AuthenticationPrincipal Jwt jwt) {
        log.warn("CRITICAL: Manual database or administrative freeze initiated on member profile: {}", memberId);
        fraudService.blockAccount(memberId, reason, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Member account has been locked down and isolated", null));
    }

    @PatchMapping("/members/{memberId}/unblock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> reinstateMember(
            @PathVariable UUID memberId,
            @AuthenticationPrincipal Jwt jwt) {
        log.info("Reinstating member account profile to active ledger participation: {}", memberId);
        fraudService.unblockAccount(memberId, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Member account permissions restored successfully", null));
    }

    // ===================================================================================
    // AI Active Learning & Drift Monitoring Integration Endpoints
    // ===================================================================================

    @GetMapping("/ai-status/performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<Map<String, Object>> getAiPerformance() {
        log.info("Fetching AI model performance statistics");
        FraudFeedbackService.FeedbackStats stats = fraudFeedbackService.calculateFeedbackStats();
        
        Map<String, Object> response = new HashMap<>();
        response.put("totalAlerts", stats.totalAlerts);
        response.put("feedbackProvided", stats.totalFeedback);
        response.put("pendingReview", stats.totalAlerts - stats.totalFeedback);
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/ai-status/uncertainty-queue")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<Map<String, Object>> getUncertaintyQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        
        log.info("Fetching AI uncertainty active-learning queue");
        List<FraudAlert> rawAlerts = fraudFeedbackService.getAlertsAwaitingFeedback();
        
        List<Map<String, Object>> mappedAlerts = rawAlerts.stream().map(a -> {
            Map<String, Object> map = new HashMap<>();
            map.put("alertId", a.getAlertId()); // Fixed: Changed from a.getId() to a.getAlertId()
            map.put("memberName", a.getMember() != null ? a.getMember().getFullName() : "Unknown");
            return map;
        }).collect(Collectors.toList());
        
        Map<String, Object> response = new HashMap<>();
        response.put("alerts", mappedAlerts);
        
        return ResponseEntity.ok(response);
    }
}
