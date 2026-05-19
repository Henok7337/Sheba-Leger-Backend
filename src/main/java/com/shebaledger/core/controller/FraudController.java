package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.ResolveAlertRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.dto.response.FraudDashboardResponse;
import com.shebaledger.core.service.FraudService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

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
}
