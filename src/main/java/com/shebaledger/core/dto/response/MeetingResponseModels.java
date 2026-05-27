package com.shebaledger.core.dto.response;

import com.shebaledger.core.entity.MeetingAttendance;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class MeetingResponseModels {

    public record MeetingMemberView(
            UUID memberId,
            String identityUserId,
            String fullName,
            String role,
            BigDecimal totalSavings,
            BigDecimal totalShares
    ) {
    }

    public record MeetingStartResponse(
            UUID meetingId,
            UUID groupId,
            String confirmationMessage,
            Instant startedAt,
            List<MeetingMemberView> members
    ) {
    }

    public record MeetingContributionResponse(
            UUID meetingId,
            UUID memberId,
            BigDecimal amount,
            BigDecimal shares,
            BigDecimal totalMeetingContribution,
            BigDecimal totalMeetingShares
    ) {
    }

    public record MeetingTotalsResponse(
            UUID meetingId,
            BigDecimal totalContribution,
            BigDecimal totalShares
    ) {
    }

    public record MemberShareoutResponse(
            UUID memberId,
            String fullName,
            BigDecimal totalShares,
            BigDecimal shareValue,
            BigDecimal totalShareMoney
    ) {
    }

    public record MeetingShareoutResponse(
            UUID meetingId,
            BigDecimal groupShareValue,
            List<MemberShareoutResponse> members
    ) {
    }

    public record MeetingCollectedTodayResponse(
            UUID meetingId,
            BigDecimal collectedToday
    ) {
    }

    public record MeetingLoanProcessingResponse(
            UUID loanId,
            UUID memberId,
            BigDecimal principal,
            Integer riskScore,
            String riskBand,
            String riskSource
    ) {
    }

    public record MemberAccordionResponse(
            UUID memberId,
            String fullName,
            BigDecimal meetingContribution,
            Integer riskScore,
            String riskBand,
            long activeLoans
    ) {
    }

    public record MeetingAccordionResponse(
            UUID meetingId,
            List<MemberAccordionResponse> members
    ) {
    }

    public record MeetingAttendanceResponse(
            UUID meetingId,
            UUID memberId,
            String identityUserId,
            MeetingAttendance.AttendanceStatus status
    ) {
    }

    public record AvailableMeetingResponse(
            UUID meetingId,
            UUID groupId,
            String groupName,
            String status,
            String confirmationMessage,
            Instant startedAt,
            Instant closedAt
    ) {
    }

    public record MeetingLifecycleResponse(
            UUID meetingId,
            String status,
            String message,
            Instant updatedAt
    ) {
    }

    public record ShareoutMemberPayout(
            UUID memberId,
            String identityUserId,
            String fullName,
            BigDecimal totalShares,
            BigDecimal shareValue,
            BigDecimal payout
    ) {
    }

    public record InitiateShareoutResponse(
            UUID meetingId,
            UUID groupId,
            BigDecimal shareValue,
            BigDecimal totalDistributed,
            Instant executedAt,
            List<ShareoutMemberPayout> payouts
    ) {
    }

    private MeetingResponseModels() {
    }
}

