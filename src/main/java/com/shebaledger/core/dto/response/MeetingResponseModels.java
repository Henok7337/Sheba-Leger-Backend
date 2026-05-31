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

    public record MemberCollectionEntry(
            UUID memberId,
            String identityUserId,
            String memberName,
            BigDecimal amountToday
    ) {
    }

    public record CollectedTodayDetailResponse(
            UUID meetingId,
            String date,
            BigDecimal totalCollectedToday,
            List<MemberCollectionEntry> members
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

    public record ContributionEntry(
            UUID contributionId,
            UUID memberId,
            String identityUserId,
            String memberName,
            BigDecimal amount,
            BigDecimal shares,
            Instant contributedAt
    ) {
    }

    public record MeetingContributionsListResponse(
            UUID meetingId,
            List<ContributionEntry> contributions,
            BigDecimal totalAmount,
            BigDecimal totalShares
    ) {
    }

    public record ProcessedLoanEntry(
            UUID loanId,
            UUID memberId,
            String identityUserId,
            String memberName,
            BigDecimal principal,
            Integer riskScore,
            String riskBand,
            String status,
            Instant dueDate,
            Instant processedAt
    ) {
    }

    public record MeetingProcessedLoansResponse(
            UUID meetingId,
            List<ProcessedLoanEntry> loans,
            long totalLoans
    ) {
    }

    public record ContributionSavedEntry(
            UUID memberId,
            String identityUserId,
            String memberName,
            BigDecimal amount,
            BigDecimal shares
    ) {
    }

    public record BulkContributionResponse(
            UUID meetingId,
            List<ContributionSavedEntry> saved,
            BigDecimal totalMeetingContribution,
            BigDecimal totalMeetingShares
    ) {
    }

    public record AttendanceSavedEntry(
            UUID memberId,
            String identityUserId,
            String memberName,
            MeetingAttendance.AttendanceStatus status
    ) {
    }

    public record BulkAttendanceResponse(
            UUID meetingId,
            List<AttendanceSavedEntry> saved,
            long totalPresent,
            long totalLate,
            long totalAbsent
    ) {
    }

    public record AttendanceEntry(
            UUID attendanceId,
            UUID memberId,
            String identityUserId,
            String memberName,
            MeetingAttendance.AttendanceStatus status,
            String markedBy,
            Instant markedAt
    ) {
    }

    public record MeetingAttendanceListResponse(
            UUID meetingId,
            List<AttendanceEntry> attendance,
            long totalPresent,
            long totalLate,
            long totalAbsent,
            long totalMembers
    ) {
    }

    public record GroupContributionSummaryResponse(
            UUID groupId,
            String groupName,
            BigDecimal totalContributions,
            long meetingCount
    ) {
    }

    public record GroupLoanSummaryResponse(
            UUID groupId,
            String groupName,
            long totalLoans,
            BigDecimal totalPrincipal,
            BigDecimal outstandingPrincipal
    ) {
    }

    public record ShareoutEntry(
            UUID transactionId,
            UUID memberId,
            String memberName,
            BigDecimal amount,
            Instant executedAt
    ) {
    }

    public record GroupShareoutSummaryResponse(
            UUID groupId,
            String groupName,
            List<ShareoutEntry> shareouts,
            BigDecimal totalDistributed
    ) {
    }

    public record MeetingLoanBorrowerEntry(
            UUID loanId,
            UUID memberId,
            String identityUserId,
            String memberName,
            BigDecimal principal,
            BigDecimal amountRepaid,
            BigDecimal outstanding,
            String status,
            Integer riskScore,
            String riskBand,
            Instant dueDate,
            Instant processedAt
    ) {
    }

    public record MeetingLoanAnalyticsResponse(
            UUID meetingId,
            List<MeetingLoanBorrowerEntry> borrowers,
            long totalBorrowers,
            BigDecimal totalPrincipalDisbursed,
            BigDecimal totalOutstanding,
            BigDecimal totalRepaid
    ) {
    }

    public record GroupLoanEntry(
            UUID loanId,
            UUID memberId,
            String identityUserId,
            String memberName,
            BigDecimal principal,
            BigDecimal amountRepaid,
            BigDecimal outstanding,
            String status,
            Integer riskScore,
            String riskBand,
            Instant dueDate,
            Instant issuedAt
    ) {
    }

    public record GroupLoansResponse(
            UUID groupId,
            String groupName,
            List<GroupLoanEntry> loans,
            long totalLoans,
            BigDecimal totalPrincipal,
            BigDecimal totalOutstanding,
            BigDecimal totalRepaid
    ) {
    }

    private MeetingResponseModels() {
    }
}

