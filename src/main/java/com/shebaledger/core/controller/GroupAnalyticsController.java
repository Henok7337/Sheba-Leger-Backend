package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.MeetingResponseModels;
import com.shebaledger.core.service.GroupAnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/v1/groups")
public class GroupAnalyticsController {

    private final GroupAnalyticsService analyticsService;

    public GroupAnalyticsController(GroupAnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/{groupId}/total-contributions")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.GroupContributionSummaryResponse>> totalContributions(
            @PathVariable UUID groupId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getGroupTotalContributions(groupId)));
    }

    @GetMapping("/{groupId}/total-loans")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.GroupLoanSummaryResponse>> totalLoans(
            @PathVariable UUID groupId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getGroupTotalLoans(groupId)));
    }

    @GetMapping("/{groupId}/shareouts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.GroupShareoutSummaryResponse>> shareouts(
            @PathVariable UUID groupId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getGroupShareouts(groupId)));
    }

    @GetMapping("/{groupId}/loans/members")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER','SECRETARY','AUDITOR')")
    public ResponseEntity<ApiResponse<MeetingResponseModels.GroupLoansResponse>> groupLoanMembers(
            @PathVariable UUID groupId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getGroupLoanMembers(groupId)));
    }
}