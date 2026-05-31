package com.shebaledger.core.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class SuperAdminResponseModels {

    public record DefaulterEntry(
            UUID loanId,
            UUID memberId,
            String identityUserId,
            String fullName,
            UUID groupId,
            String groupName,
            BigDecimal principal,
            BigDecimal amountRepaid,
            BigDecimal outstandingAmount,
            Instant dueDate
    ) {
    }

    public record SystemOverviewResponse(
            BigDecimal totalCapital,
            BigDecimal totalContributions,
            BigDecimal totalShareouts,
            BigDecimal totalSavings,
            BigDecimal outstandingLoans,
            long activeGroups,
            long totalGroups,
            long totalMembers,
            List<DefaulterEntry> defaulters,
            long totalDefaulters
    ) {
    }

    public record CrossTenantLoanEntry(
            UUID loanId,
            UUID memberId,
            String identityUserId,
            String memberName,
            UUID groupId,
            String groupName,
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

    public record CrossTenantLoanMonitorResponse(
            List<CrossTenantLoanEntry> loans,
            long totalLoans,
            BigDecimal totalPrincipal,
            BigDecimal totalOutstanding,
            BigDecimal totalRepaid,
            long totalGroups
    ) {
    }

    private SuperAdminResponseModels() {
    }
}