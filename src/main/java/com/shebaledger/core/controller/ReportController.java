package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.*;
import com.shebaledger.core.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.io.File;
import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/v1/reports")

@SecurityRequirement(name = "oauth2")
public class ReportController {
    private final ReportService reportService;

    /* ------------------------------------------------------------------ */
    /*  Summary                                                             */
    /* ------------------------------------------------------------------ */
    @GetMapping("/summary")
    @Operation(summary = "All-reports platform summary (KPIs at a glance)")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<AllReportsSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getAllReportsSummary()));
    }

    /* ------------------------------------------------------------------ */
    /*  Group Performance                                                   */
    /* ------------------------------------------------------------------ */
    @GetMapping("/group-performance")
    @Operation(summary = "Group-level performance metrics")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<GroupPerformanceResponse>>> getGroupPerformance(@RequestParam(required = false) UUID locationId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getGroupPerformance(locationId)));
    }

    @GetMapping("/group-performance/export/excel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<Resource> exportGroupPerformanceExcel(@RequestParam(required = false) UUID locationId) throws Exception {
        File file = reportService.exportGroupPerformanceExcel(locationId);
        Resource resource = new FileSystemResource(file);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")).header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"group-performance-" + Instant.now().toEpochMilli() + ".xlsx\"").body(resource);
    }

    /* ------------------------------------------------------------------ */
    /*  Loan Performance                                                    */
    /* ------------------------------------------------------------------ */
    @GetMapping("/loan-performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<LoanPerformanceResponse>> getLoanPerformance(@RequestParam(required = false) UUID groupId, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getLoanPerformance(groupId, from, to)));
    }

    /* ------------------------------------------------------------------ */
    /*  Member Insights                                                     */
    /* ------------------------------------------------------------------ */
    @GetMapping("/member-insights")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<MemberInsightsResponse>> getMemberInsights(@RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getMemberInsights(groupId)));
    }

    /* ------------------------------------------------------------------ */
    /*  Compliance / NBE                                                    */
    /* ------------------------------------------------------------------ */
    @GetMapping("/compliance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<ComplianceReportResponse>> getComplianceReport(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from, @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getComplianceReport(from, to)));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ReportController(final ReportService reportService) {
        this.reportService = reportService;
    }
}
