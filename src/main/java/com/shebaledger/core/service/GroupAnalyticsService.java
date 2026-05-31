package com.shebaledger.core.service;

import com.shebaledger.core.dto.response.MeetingResponseModels;
import com.shebaledger.core.dto.response.SuperAdminResponseModels;
import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.repository.*;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class GroupAnalyticsService {

    private final VSLAGroupRepository groupRepository;
    private final MeetingContributionRepository contributionRepository;
    private final LoanRepository loanRepository;
    private final TransactionRepository transactionRepository;
    private final MemberRepository memberRepository;

    public GroupAnalyticsService(VSLAGroupRepository groupRepository,
                                 MeetingContributionRepository contributionRepository,
                                 LoanRepository loanRepository,
                                 TransactionRepository transactionRepository,
                                 MemberRepository memberRepository) {
        this.groupRepository = groupRepository;
        this.contributionRepository = contributionRepository;
        this.loanRepository = loanRepository;
        this.transactionRepository = transactionRepository;
        this.memberRepository = memberRepository;
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.GroupContributionSummaryResponse getGroupTotalContributions(UUID groupId) {
        VSLAGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new EntityNotFoundException("Group not found"));
        BigDecimal total = contributionRepository.sumAmountByGroup(groupId);
        long meetingCount = contributionRepository.countDistinctMeetingsByGroup(groupId);
        return new MeetingResponseModels.GroupContributionSummaryResponse(
                group.getId(),
                group.getGroupName(),
                total,
                meetingCount
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.GroupLoanSummaryResponse getGroupTotalLoans(UUID groupId) {
        VSLAGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new EntityNotFoundException("Group not found"));
        long totalLoans = loanRepository.countAllByGroup(groupId);
        BigDecimal totalPrincipal = loanRepository.sumTotalPrincipalByGroup(groupId);
        BigDecimal outstanding = loanRepository.sumOutstandingByGroup(groupId);
        return new MeetingResponseModels.GroupLoanSummaryResponse(
                group.getId(),
                group.getGroupName(),
                totalLoans,
                totalPrincipal != null ? totalPrincipal : BigDecimal.ZERO,
                outstanding != null ? outstanding : BigDecimal.ZERO
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.GroupShareoutSummaryResponse getGroupShareouts(UUID groupId) {
        VSLAGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new EntityNotFoundException("Group not found"));
        List<Transaction> txList = transactionRepository.findShareoutsByGroup(groupId);

        List<MeetingResponseModels.ShareoutEntry> entries = txList.stream()
                .map(t -> {
                    Member m = t.getMember();
                    String memberName = m != null ? m.getFullName() : "Unknown";
                    UUID memberId = m != null ? m.getId() : null;
                    return new MeetingResponseModels.ShareoutEntry(
                            t.getId(),
                            memberId,
                            memberName,
                            t.getAmount(),
                            t.getTransactionTimestamp()
                    );
                })
                .toList();

        BigDecimal totalDistributed = txList.stream()
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MeetingResponseModels.GroupShareoutSummaryResponse(
                group.getId(),
                group.getGroupName(),
                entries,
                totalDistributed
        );
    }

    @Transactional(readOnly = true)
    public SuperAdminResponseModels.SystemOverviewResponse getSystemOverview() {
        BigDecimal totalCapital = groupRepository.sumTotalCapitalAll();
        BigDecimal totalContributions = contributionRepository.sumAmountAll();
        BigDecimal totalShareouts = transactionRepository.sumShareoutsAll();
        BigDecimal totalSavings = memberRepository.sumTotalSavingsAll();
        BigDecimal outstandingLoans = loanRepository.sumOutstandingAllGroups();
        long activeGroups = groupRepository.countByStatus(VSLAGroup.GroupStatus.ACTIVE);
        long totalGroups = groupRepository.count();
        long totalMembers = memberRepository.count();

        List<Loan> defaultedLoans = loanRepository.findAllDefaulted();
        List<SuperAdminResponseModels.DefaulterEntry> defaulters = defaultedLoans.stream()
                .map(l -> {
                    Member m = l.getMember();
                    VSLAGroup g = m.getGroup();
                    BigDecimal outstanding = l.getPrincipal()
                            .subtract(l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO);
                    return new SuperAdminResponseModels.DefaulterEntry(
                            l.getId(),
                            m.getId(),
                            m.getIdentityUserId(),
                            m.getFullName(),
                            g.getId(),
                            g.getGroupName(),
                            l.getPrincipal(),
                            l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO,
                            outstanding,
                            l.getDueDate()
                    );
                })
                .toList();

        return new SuperAdminResponseModels.SystemOverviewResponse(
                totalCapital != null ? totalCapital : BigDecimal.ZERO,
                totalContributions != null ? totalContributions : BigDecimal.ZERO,
                totalShareouts != null ? totalShareouts : BigDecimal.ZERO,
                totalSavings != null ? totalSavings : BigDecimal.ZERO,
                outstandingLoans != null ? outstandingLoans : BigDecimal.ZERO,
                activeGroups,
                totalGroups,
                totalMembers,
                defaulters,
                defaulters.size()
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.GroupLoansResponse getGroupLoanMembers(UUID groupId) {
        VSLAGroup group = groupRepository.findById(groupId)
                .orElseThrow(() -> new EntityNotFoundException("Group not found"));
        List<Loan> loans = loanRepository.findByGroupId(groupId);

        List<MeetingResponseModels.GroupLoanEntry> entries = loans.stream()
                .map(l -> {
                    Member m = l.getMember();
                    BigDecimal repaid = l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO;
                    BigDecimal outstanding = l.getPrincipal().subtract(repaid).max(BigDecimal.ZERO);
                    return new MeetingResponseModels.GroupLoanEntry(
                            l.getId(),
                            m.getId(),
                            m.getIdentityUserId(),
                            m.getFullName(),
                            l.getPrincipal(),
                            repaid,
                            outstanding,
                            l.getStatus().name(),
                            l.getRiskScore(),
                            toRiskBand(l.getRiskScore()),
                            l.getDueDate(),
                            l.getCreatedAt()
                    );
                })
                .toList();

        BigDecimal totalPrincipal = loans.stream()
                .map(Loan::getPrincipal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRepaid = loans.stream()
                .map(l -> l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = totalPrincipal.subtract(totalRepaid).max(BigDecimal.ZERO);

        return new MeetingResponseModels.GroupLoansResponse(
                group.getId(),
                group.getGroupName(),
                entries,
                entries.size(),
                totalPrincipal,
                totalOutstanding,
                totalRepaid
        );
    }

    @Transactional(readOnly = true)
    public SuperAdminResponseModels.CrossTenantLoanMonitorResponse getCrossTenantLoanMonitor() {
        List<Loan> loans = loanRepository.findAllWithMemberAndGroup();

        List<SuperAdminResponseModels.CrossTenantLoanEntry> entries = loans.stream()
                .map(l -> {
                    Member m = l.getMember();
                    VSLAGroup g = m.getGroup();
                    BigDecimal repaid = l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO;
                    BigDecimal outstanding = l.getPrincipal().subtract(repaid).max(BigDecimal.ZERO);
                    return new SuperAdminResponseModels.CrossTenantLoanEntry(
                            l.getId(),
                            m.getId(),
                            m.getIdentityUserId(),
                            m.getFullName(),
                            g.getId(),
                            g.getGroupName(),
                            l.getPrincipal(),
                            repaid,
                            outstanding,
                            l.getStatus().name(),
                            l.getRiskScore(),
                            toRiskBand(l.getRiskScore()),
                            l.getDueDate(),
                            l.getCreatedAt()
                    );
                })
                .toList();

        BigDecimal totalPrincipal = loans.stream()
                .map(Loan::getPrincipal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalRepaid = loans.stream()
                .map(l -> l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOutstanding = totalPrincipal.subtract(totalRepaid).max(BigDecimal.ZERO);
        long totalGroups = loans.stream()
                .map(l -> l.getMember().getGroup().getId())
                .distinct()
                .count();

        return new SuperAdminResponseModels.CrossTenantLoanMonitorResponse(
                entries,
                entries.size(),
                totalPrincipal,
                totalOutstanding,
                totalRepaid,
                totalGroups
        );
    }

    private String toRiskBand(Integer score) {
        if (score == null) return "UNKNOWN";
        if (score >= 75)   return "LOW";
        if (score >= 50)   return "MEDIUM";
        if (score >= 25)   return "FAIR";
        return "HIGH";
    }
}