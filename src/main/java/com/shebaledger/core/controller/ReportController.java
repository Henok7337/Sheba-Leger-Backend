package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.*;
import com.shebaledger.core.service.ReportService;
import com.shebaledger.core.service.RegionalDistributionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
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
    private final RegionalDistributionService regionalDistributionService;

    /* ------------------------------------------------------------------ */
    /*  Summary                                                             */
    /* ------------------------------------------------------------------ */
    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<AllReportsSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getAllReportsSummary()));
    }

    @GetMapping("/ledger-summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<LedgerSummaryResponse>> getLedgerSummary() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getLedgerSummary()));
    }

    /* ------------------------------------------------------------------ */
    /*  Group Performance                                                   */
    /* ------------------------------------------------------------------ */
    @GetMapping("/group-performance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<GroupPerformanceResponse>>> getGroupPerformance(@RequestParam(required = false) UUID locationId, @RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getGroupPerformance(locationId, groupId)));
    }

    @GetMapping("/regional-distribution")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<RegionalDistributionResponse>>> getRegionalDistribution(
            @RequestParam(required = false) String region) {
        return ResponseEntity.ok(ApiResponse.ok(regionalDistributionService.getRegionalDistribution(region)));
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
    /*  Compliance / NBE                                                    */
    /* ------------------------------------------------------------------ */
    @GetMapping("/filters/options")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getReportFilterOptions() {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getReportFilterOptions()));
    }

    @GetMapping("/financial-summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFinancialSummary(
            @RequestParam(defaultValue = "LAST_MONTH") ReportService.TimePreset timePreset,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "GREGORIAN") ReportService.CalendarType calendarType,
            @RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getFinancialSummary(timePreset, from, to, calendarType, groupId)));
    }

    @GetMapping("/audit-log")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getAuditLogReport(
            @RequestParam(defaultValue = "LAST_MONTH") ReportService.TimePreset timePreset,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "GREGORIAN") ReportService.CalendarType calendarType,
            @RequestParam(required = false) List<String> actions,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String actionType) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getAuditLogReport(timePreset, from, to, calendarType, actions, groupId, search, actionType)));
    }

    @GetMapping("/audit-log/{logId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAuditLogEntryDetail(@PathVariable String logId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getAuditLogEntryDetail(logId)));
    }


    @GetMapping("/defaulter-report")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<DefaulterReportRowResponse>>> getDefaulterReport(
            @RequestParam(defaultValue = "LAST_MONTH") ReportService.TimePreset timePreset,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "GREGORIAN") ReportService.CalendarType calendarType,
            @RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getDefaulterReport(timePreset, from, to, calendarType, groupId)));
    }

    @GetMapping("/share-out-document")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<List<ShareOutDocumentRowResponse>>> getShareOutDocument(
            @RequestParam(defaultValue = "LAST_MONTH") ReportService.TimePreset timePreset,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "GREGORIAN") ReportService.CalendarType calendarType,
            @RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(reportService.getShareOutDocumentReport(timePreset, from, to, calendarType, groupId)));
    }

    @GetMapping("/export/{format}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<Resource> exportReports(
            @PathVariable ReportService.ExportFormat format,
            @RequestParam(required = false) String reportType,
            @RequestParam(defaultValue = "LAST_MONTH") ReportService.TimePreset timePreset,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "GREGORIAN") ReportService.CalendarType calendarType,
            @RequestParam(required = false) List<String> actions,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String actionType) throws Exception {
        ReportService.ExportReportType resolvedType = reportService.resolveExportReportType(reportType, actions);
        File file = reportService.exportReports(format, reportType, timePreset, from, to, calendarType, actions, groupId, search, actionType);
        String extension = format == ReportService.ExportFormat.EXCEL ? ".xlsx" : ".pdf";
        MediaType mediaType = format == ReportService.ExportFormat.EXCEL
                ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                : MediaType.APPLICATION_PDF;

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"reports-" + resolvedType.name().toLowerCase(Locale.ROOT) + "-" + Instant.now().toEpochMilli() + extension + "\"")
                .body(new FileSystemResource(file));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ReportController(final ReportService reportService, final RegionalDistributionService regionalDistributionService) {
        this.reportService = reportService;
        this.regionalDistributionService = regionalDistributionService;
    }
}
