package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.dto.response.FraudDashboardResponse;
import com.shebaledger.core.service.FraudService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST Controller providing administrative endpoints for operational fraud monitoring,
 * alert analysis, threat resolution, and malicious account isolation.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/fraud")
@RequiredArgsConstructor
public class FraudController {

    private final FraudService fraudService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<ApiResponse<FraudDashboardResponse>> getFraudDashboard() {
        log.info("Fetching real-time internal fraud indicators and critical metrics dashboard");
        FraudDashboardResponse dashboard = fraudService.getDashboardMetrics();
        return ResponseEntity.ok(ApiResponse.success("Dashboard data retrieved successfully", dashboard));
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<ApiResponse<Page<FraudAlertResponse>>> getPaginatedAlerts(
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        log.info("Querying fraud alerts ledger with filters - Group: {}, Severity: {}, Active: {}", groupId, severity, active);
        Page<FraudAlertResponse> alerts = fraudService.getFilteredAlerts(groupId, severity, active, pageable);
        return ResponseEntity.ok(ApiResponse.success("Alert records filtered successfully", alerts));
    }

    @GetMapping("/alerts/{alertId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'AUDITOR')")
    public ResponseEntity<ApiResponse<FraudAlertResponse>> getAlertDetails(@PathVariable UUID alertId) {
        log.info("Retrieving comprehensive diagnostic evidence for fraud alert: {}", alertId);
        FraudAlertResponse alert = fraudService.getAlertDetailsById(alertId);
        return ResponseEntity.ok(ApiResponse.success("Alert diagnostic details retrieved", alert));
    }

    @PatchMapping("/alerts/{alertId}/resolve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> resolveFraudAlert(
            @PathVariable UUID alertId,
            @RequestBody com.shebaledger.core.dto.request.ResolveAlertRequest request) {
        log.info("Applying resolution action to threat alert: {}, Status: {}", alertId, request.getStatus());
        fraudService.resolveAlert(alertId, request.getStatus(), request.getResolutionNotes());
        return ResponseEntity.ok(ApiResponse.success("Alert state updated and archived successfully"));
    }

    @PatchMapping("/members/{memberId}/block")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> suspendMaliciousMember(@PathVariable UUID memberId) {
        log.warn("CRITICAL: Manual database or administrative freeze initiated on member profile: {}", memberId);
        fraudService.updateMemberStatus(memberId, "SUSPENDED");
        return ResponseEntity.ok(ApiResponse.success("Member account has been locked down and isolated"));
    }

    @PatchMapping("/members/{memberId}/unblock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> reinstateMember(@PathVariable UUID memberId) {
        log.info("Reinstating member account profile to active ledger participation: {}", memberId);
        fraudService.updateMemberStatus(memberId, "ACTIVE");
        return ResponseEntity.ok(ApiResponse.success("Member account permissions restored successfully"));
    }
}
