package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.SuperAdminResponseModels;
import com.shebaledger.core.service.GroupAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/admin")
public class SuperAdminController {

    private final GroupAnalyticsService analyticsService;

    public SuperAdminController(GroupAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SuperAdminResponseModels.SystemOverviewResponse>> systemOverview() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getSystemOverview()));
    }

    @GetMapping("/loans/cross-tenant")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SuperAdminResponseModels.CrossTenantLoanMonitorResponse>> crossTenantLoans() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getCrossTenantLoanMonitor()));
    }
}