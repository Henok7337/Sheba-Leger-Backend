package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.*;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.MeetingResponseModels;
import com.shebaledger.core.service.MeetingManagementService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/v1/meetings")
public class MeetingManagementController {
    private final MeetingManagementService meetingService;

    public MeetingManagementController(MeetingManagementService meetingService) {
        this.meetingService = meetingService;
    }

    @PostMapping("/start")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingStartResponse>> startMeeting(
            @Valid @RequestBody StartMeetingRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Meeting start confirmation prepared", meetingService.startMeeting(req, jwt.getSubject())));
    }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<java.util.List<MeetingResponseModels.AvailableMeetingResponse>>> availableMeetings(
            @RequestParam(required = false) UUID groupId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getAvailableMeetings(groupId)));
    }

    @GetMapping("/closed")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<java.util.List<MeetingResponseModels.AvailableMeetingResponse>>> closedMeetings(
            @RequestParam(required = false) UUID groupId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getClosedMeetings(groupId)));
    }

    @PutMapping("/{meetingId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingLifecycleResponse>> editMeeting(
            @PathVariable UUID meetingId,
            @Valid @RequestBody EditMeetingRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.editMeeting(meetingId, req)));
    }

    @GetMapping("/{meetingId}/contributions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingContributionsListResponse>> getContributions(
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getContributions(meetingId)));
    }

    @PostMapping("/{meetingId}/contributions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.BulkContributionResponse>> addContributions(
            @PathVariable UUID meetingId,
            @Valid @RequestBody BulkContributionRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Contributions saved", meetingService.addContributions(meetingId, req)));
    }

    @GetMapping("/{meetingId}/contributions/total")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingTotalsResponse>> meetingTotals(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getMeetingTotals(meetingId)));
    }

    @GetMapping("/{meetingId}/shareout")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingShareoutResponse>> shareout(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getMeetingShareout(meetingId)));
    }

    @GetMapping("/{meetingId}/collected-today")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.CollectedTodayDetailResponse>> collectedToday(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getCollectedToday(meetingId)));
    }

    @PostMapping("/{meetingId}/collected-today")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.CollectedTodayDetailResponse>> collectedByDate(
            @PathVariable UUID meetingId,
            @RequestBody(required = false) com.shebaledger.core.dto.request.CollectedTodayRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getCollectedByDate(meetingId, req)));
    }

    @GetMapping("/{meetingId}/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingAttendanceListResponse>> getAttendance(
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getAttendance(meetingId)));
    }

    @GetMapping("/{meetingId}/loans/processed")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingProcessedLoansResponse>> getLoansProcessed(
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getLoansProcessed(meetingId)));
    }

    @GetMapping("/{meetingId}/loans/analytics")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingLoanAnalyticsResponse>> getMeetingLoanAnalytics(
            @PathVariable UUID meetingId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getMeetingLoanAnalytics(meetingId)));
    }

    // SECRETARY is included because the secretary runs the in-meeting workflow
    // (attendance -> contributions -> loans) per the meeting-mode design; final
    // treasurer/committee co-authorization for disbursement is handled separately
    // via the Identity Server lock-box approval flow.
    @PostMapping("/{meetingId}/loans/process")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingLoanProcessingResponse>> processLoan(
            @PathVariable UUID meetingId,
            @Valid @RequestBody MeetingLoanProcessingRequest req
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Loan processed", meetingService.processLoan(meetingId, req)));
    }

    @GetMapping("/{meetingId}/accordion")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingAccordionResponse>> accordion(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getAccordion(meetingId)));
    }

    @PostMapping("/{meetingId}/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.BulkAttendanceResponse>> markAttendances(
            @PathVariable UUID meetingId,
            @Valid @RequestBody BulkAttendanceRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Attendance saved", meetingService.markAttendances(meetingId, req, jwt.getSubject())));
    }

    @PostMapping("/{meetingId}/shareout/initiate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.InitiateShareoutResponse>> initiateShareout(
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Share-out initiated", meetingService.initiateShareout(meetingId, jwt.getSubject())));
    }

    @PostMapping("/{meetingId}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> closeMeeting(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok("Meeting closed", meetingService.closeMeeting(meetingId)));
    }

    @PostMapping("/{meetingId}/cancel")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingLifecycleResponse>> cancelMeeting(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.cancelMeeting(meetingId)));
    }

    @DeleteMapping("/{meetingId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.MeetingLifecycleResponse>> deleteMeeting(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.deleteMeeting(meetingId)));
    }
}

