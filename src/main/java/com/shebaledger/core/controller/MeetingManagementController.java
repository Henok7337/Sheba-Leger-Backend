package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.CloseMeetingRequest;
import com.shebaledger.core.dto.request.MeetingAttendanceRequest;
import com.shebaledger.core.dto.request.MeetingContributionRequest;
import com.shebaledger.core.dto.request.MeetingLoanProcessRequest;
import com.shebaledger.core.dto.request.StartMeetingRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.service.MeetingManagementService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/v1/meetings")
@SecurityRequirement(name = "oauth2")
public class MeetingManagementController {

    private final MeetingManagementService meetingService;

    public MeetingManagementController(MeetingManagementService meetingService) {
        this.meetingService = meetingService;
    }

    @GetMapping("/start/confirmation")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStartConfirmation(@RequestParam UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getStartConfirmation(groupId)));
    }

    @PostMapping("/start")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> startMeeting(@Valid @RequestBody StartMeetingRequest req,
                                                                          @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Meeting started", meetingService.startMeeting(req, jwt.getSubject())));
    }

    @GetMapping("/{meetingId}/members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','TREASURER','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getMeetingMembers(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getMeetingMembers(meetingId)));
    }

    @PostMapping("/{meetingId}/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> markAttendance(@PathVariable UUID meetingId,
                                                                            @Valid @RequestBody MeetingAttendanceRequest req,
                                                                            @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Attendance updated", meetingService.markAttendance(meetingId, req, jwt.getSubject())));
    }

    @GetMapping("/{meetingId}/attendance")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','TREASURER','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAttendance(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getAttendance(meetingId)));
    }

    @PostMapping("/{meetingId}/savings/contribution")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','TREASURER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> contributeSavings(@PathVariable UUID meetingId,
                                                                               @Valid @RequestBody MeetingContributionRequest req,
                                                                               @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Contribution recorded", meetingService.recordContribution(meetingId, req, jwt.getSubject())));
    }

    @GetMapping("/{meetingId}/savings/total")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','TREASURER','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSavingsTotal(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getTotalSavings(meetingId)));
    }

    @PostMapping("/{meetingId}/loans/process")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','TREASURER','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> processLoan(@PathVariable UUID meetingId,
                                                                         @Valid @RequestBody MeetingLoanProcessRequest req,
                                                                         @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Loan processed", meetingService.processLoan(meetingId, req, jwt.getSubject())));
    }

    @GetMapping("/{meetingId}/loans/risk")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','TREASURER','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getLoanRiskAccordion(@PathVariable UUID meetingId) {
        return ResponseEntity.ok(ApiResponse.ok(meetingService.getLoanRiskForMeeting(meetingId)));
    }

    @PostMapping("/{meetingId}/close")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','CHAIRPERSON')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> closeMeeting(@PathVariable UUID meetingId,
                                                                          @Valid @RequestBody CloseMeetingRequest req,
                                                                          @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Meeting closed", meetingService.closeMeeting(meetingId, req, jwt.getSubject())));
    }
}

