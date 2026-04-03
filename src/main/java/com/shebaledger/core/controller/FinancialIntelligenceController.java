package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.GroupPerformanceResponse;
import com.shebaledger.core.dto.response.LoanPerformanceResponse;
import com.shebaledger.core.dto.response.MemberInsightsResponse;
import com.shebaledger.core.service.ReportService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/financial-intelligence")
@SecurityRequirement(name = "oauth2")
public class FinancialIntelligenceController {
    private final ReportService reportService;

    @GetMapping("/group-performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<GroupPerformanceResponse>>> getGroupPerformance(@RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getGroupPerformance(null, groupId)));
    }

    @GetMapping("/loan-performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<LoanPerformanceResponse>> getLoanPerformance(@RequestParam(required = false) UUID groupId,
                                                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                                                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getLoanPerformance(groupId, from, to)));
    }

    @GetMapping("/member-insights")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<MemberInsightsResponse>> getMemberInsights(@RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getMemberInsights(groupId)));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FinancialIntelligenceController(final ReportService reportService) {
        this.reportService = reportService;
    }
}

