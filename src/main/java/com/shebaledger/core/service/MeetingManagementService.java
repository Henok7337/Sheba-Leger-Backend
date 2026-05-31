package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.BulkAttendanceRequest;
import com.shebaledger.core.dto.request.BulkContributionRequest;
import com.shebaledger.core.dto.request.CollectedTodayRequest;
import com.shebaledger.core.dto.request.MeetingAttendanceRequest;
import com.shebaledger.core.dto.request.MeetingContributionRequest;
import com.shebaledger.core.dto.request.EditMeetingRequest;
import com.shebaledger.core.dto.request.MeetingLoanProcessingRequest;
import com.shebaledger.core.dto.request.StartMeetingRequest;
import com.shebaledger.core.dto.response.MeetingResponseModels;
import com.shebaledger.core.entity.*;
import com.shebaledger.core.repository.*;
import com.shebaledger.core.security.IdentityServerClient;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MeetingManagementService {
    private final MeetingRepository meetingRepository;
    private final MeetingContributionRepository contributionRepository;
    private final MeetingAttendanceRepository attendanceRepository;
    private final MemberRepository memberRepository;
    private final VSLAGroupRepository groupRepository;
    private final LoanRepository loanRepository;
    private final TransactionRepository transactionRepository;
    private final IdentityServerClient identityServerClient;
    private final CommunicationService communicationService;
    private final RegionalDistributionService regionalDistributionService;

    public MeetingManagementService(MeetingRepository meetingRepository,
                                    MeetingContributionRepository contributionRepository,
                                    MeetingAttendanceRepository attendanceRepository,
                                    MemberRepository memberRepository,
                                    VSLAGroupRepository groupRepository,
                                    LoanRepository loanRepository,
                                    TransactionRepository transactionRepository,
                                    IdentityServerClient identityServerClient,
                                    CommunicationService communicationService,
                                    RegionalDistributionService regionalDistributionService) {
        this.meetingRepository = meetingRepository;
        this.contributionRepository = contributionRepository;
        this.attendanceRepository = attendanceRepository;
        this.memberRepository = memberRepository;
        this.groupRepository = groupRepository;
        this.loanRepository = loanRepository;
        this.transactionRepository = transactionRepository;
        this.identityServerClient = identityServerClient;
        this.communicationService = communicationService;
        this.regionalDistributionService = regionalDistributionService;
    }

    @Transactional
    public MeetingResponseModels.MeetingStartResponse startMeeting(StartMeetingRequest req, String actorId) {
        VSLAGroup group = groupRepository.findById(req.groupId())
                .orElseThrow(() -> new EntityNotFoundException("Group not found"));

        Meeting meeting = new Meeting();
        meeting.setGroup(group);
        meeting.setStartedBy(actorId);
        meeting.setConfirmationMessage(req.confirmationMessage() != null && !req.confirmationMessage().isBlank()
                ? req.confirmationMessage()
                : "Are you sure you want to start the meeting?");

        Meeting saved = meetingRepository.save(meeting);

        List<MeetingResponseModels.MeetingMemberView> members = req.tenantId() != null
                ? buildMemberViewsFromIdentityServer(req.tenantId(), group.getId())
                : memberRepository.findByGroup_Id(group.getId()).stream()
                        .map(this::toMeetingMemberView)
                        .toList();

        return new MeetingResponseModels.MeetingStartResponse(
                saved.getId(),
                group.getId(),
                saved.getConfirmationMessage(),
                saved.getStartedAt(),
                members
        );
    }

    @Transactional
    public MeetingResponseModels.MeetingContributionResponse addContribution(UUID meetingId,
                                                                             MeetingContributionRequest req) {
        Meeting meeting = getOpenMeeting(meetingId);
        String identityUserId = req.id().toString();
        Member member = memberRepository.findByIdentityUserId(identityUserId)
                .orElseGet(() -> autoRegisterMemberFromIdentityServer(identityUserId, meeting));

        if (!member.getGroup().getId().equals(meeting.getGroup().getId())) {
            throw new IllegalArgumentException("Member is not in this meeting's group");
        }

        BigDecimal shareValue = meeting.getGroup().getShareValue();
        BigDecimal shares = req.amount().divide(shareValue, 4, RoundingMode.HALF_UP);

        MeetingContribution contribution = new MeetingContribution();
        contribution.setMeeting(meeting);
        contribution.setMember(member);
        contribution.setAmount(req.amount());
        contribution.setShares(shares);
        contributionRepository.save(contribution);

        member.setTotalSavings(member.getTotalSavings().add(req.amount()));
        member.setTotalShares(member.getTotalShares().add(shares));
        memberRepository.save(member);

        VSLAGroup group = meeting.getGroup();
        group.setTotalCapital(group.getTotalCapital().add(req.amount()));
        groupRepository.save(group);
        regionalDistributionService.refreshAfterGroupChange();

        Transaction tx = Transaction.builder()
                .group(group)
                .member(member)
                .amount(req.amount())
                .type(Transaction.TransactionType.SAVING)
                .transactionTimestamp(Instant.now())
                .originDevice("MEETING_API")
                .build();
        transactionRepository.save(tx);

        try {
            communicationService.sendTemplateSms(member, SmsTemplate.TemplateType.CONTRIBUTION_CONFIRM, Map.of(
                    "memberName", member.getFullName(),
                    "amount", req.amount().toString(),
                    "balance", member.getTotalSavings().toString()
            ));
        } catch (Exception e) {
            // Log and continue - we don't want to fail the contribution if SMS fails
            // It's already logged in CommunicationService
        }

        return new MeetingResponseModels.MeetingContributionResponse(
                meetingId,
                member.getId(),
                req.amount(),
                shares,
                contributionRepository.sumAmountByMeeting(meetingId),
                contributionRepository.sumSharesByMeeting(meetingId)
        );
    }

    @Transactional
    public MeetingResponseModels.BulkContributionResponse addContributions(UUID meetingId,
                                                                           BulkContributionRequest req) {
        Meeting meeting = getOpenMeeting(meetingId);
        VSLAGroup group = meeting.getGroup();
        BigDecimal shareValue = group.getShareValue();

        List<MeetingResponseModels.ContributionSavedEntry> saved = new java.util.ArrayList<>();
        BigDecimal totalAdded = BigDecimal.ZERO;

        for (MeetingContributionRequest entry : req.contributions()) {
            String identityUserId = entry.id().toString();
            Member member = memberRepository.findByIdentityUserId(identityUserId)
                    .orElseGet(() -> autoRegisterMemberFromIdentityServer(identityUserId, meeting));

            if (!member.getGroup().getId().equals(group.getId())) {
                throw new IllegalArgumentException(
                        "Member " + identityUserId + " is not in this meeting's group");
            }

            BigDecimal shares = entry.amount().divide(shareValue, 4, RoundingMode.HALF_UP);

            MeetingContribution contribution = new MeetingContribution();
            contribution.setMeeting(meeting);
            contribution.setMember(member);
            contribution.setAmount(entry.amount());
            contribution.setShares(shares);
            contributionRepository.save(contribution);

            member.setTotalSavings(member.getTotalSavings().add(entry.amount()));
            member.setTotalShares(member.getTotalShares().add(shares));
            memberRepository.save(member);

            transactionRepository.save(Transaction.builder()
                    .group(group)
                    .member(member)
                    .amount(entry.amount())
                    .type(Transaction.TransactionType.SAVING)
                    .transactionTimestamp(Instant.now())
                    .originDevice("MEETING_API")
                    .build());

            try {
                communicationService.sendTemplateSms(member, SmsTemplate.TemplateType.CONTRIBUTION_CONFIRM, Map.of(
                        "memberName", member.getFullName(),
                        "amount", entry.amount().toString(),
                        "balance", member.getTotalSavings().toString()
                ));
            } catch (Exception ignored) {
            }

            totalAdded = totalAdded.add(entry.amount());
            saved.add(new MeetingResponseModels.ContributionSavedEntry(
                    member.getId(),
                    member.getIdentityUserId(),
                    member.getFullName(),
                    entry.amount(),
                    shares
            ));
        }

        group.setTotalCapital(group.getTotalCapital().add(totalAdded));
        groupRepository.save(group);
        regionalDistributionService.refreshAfterGroupChange();

        return new MeetingResponseModels.BulkContributionResponse(
                meetingId,
                saved,
                contributionRepository.sumAmountByMeeting(meetingId),
                contributionRepository.sumSharesByMeeting(meetingId)
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingTotalsResponse getMeetingTotals(UUID meetingId) {
        assertMeetingExists(meetingId);
        return new MeetingResponseModels.MeetingTotalsResponse(
                meetingId,
                contributionRepository.sumAmountByMeeting(meetingId),
                contributionRepository.sumSharesByMeeting(meetingId)
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingShareoutResponse getMeetingShareout(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        UUID groupId = meeting.getGroup().getId();
        BigDecimal shareValue = meeting.getGroup().getShareValue();

        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;

        List<MeetingResponseModels.MemberShareoutResponse> members;

        if (tenantId != null) {
            List<Map<String, Object>> allIsUsers = identityServerClient.fetchUsersByTenant(tenantId);
            String tenantIdStr = tenantId.toString();
            List<Map<String, Object>> tenantUsers = allIsUsers.stream()
                    .filter(u -> {
                        Object t = u.get("tenantId");
                        return t != null && tenantIdStr.equals(t.toString());
                    })
                    .toList();

            if (!tenantUsers.isEmpty()) {
                Map<String, Member> localByIdentityId = memberRepository.findByGroup_Id(groupId).stream()
                        .collect(Collectors.toMap(Member::getIdentityUserId, Function.identity(), (a, b) -> a));

                members = tenantUsers.stream()
                        .filter(u -> u.get("id") != null)
                        .map(u -> {
                            String isUserId = u.get("id").toString();
                            Member local = localByIdentityId.get(isUserId);
                            String fullName = u.getOrDefault("fullName", "Unknown") != null
                                    ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                            BigDecimal shares = local != null ? local.getTotalShares() : BigDecimal.ZERO;
                            return new MeetingResponseModels.MemberShareoutResponse(
                                    local != null ? local.getId() : null,
                                    fullName,
                                    shares,
                                    shareValue,
                                    shares.multiply(shareValue)
                            );
                        })
                        .toList();
                return new MeetingResponseModels.MeetingShareoutResponse(meetingId, shareValue, members);
            }
        }

        // Fallback: local members only
        members = memberRepository.findByGroup_Id(groupId).stream()
                .map(m -> new MeetingResponseModels.MemberShareoutResponse(
                        m.getId(),
                        m.getFullName(),
                        m.getTotalShares(),
                        shareValue,
                        m.getTotalShares().multiply(shareValue)
                ))
                .toList();
        return new MeetingResponseModels.MeetingShareoutResponse(meetingId, shareValue, members);
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.CollectedTodayDetailResponse getCollectedToday(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Instant from = today.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant to   = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1);

        List<MeetingContribution> todayContributions =
                contributionRepository.findByMeeting_IdAndCreatedAtBetween(meetingId, from, to);

        // Build IS name index for enrichment
        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;
        Map<String, String> identityNames = new java.util.HashMap<>();
        if (tenantId != null) {
            identityServerClient.fetchUsersByTenant(tenantId).stream()
                    .filter(u -> u.get("id") != null)
                    .forEach(u -> {
                        String name = u.getOrDefault("fullName", "Unknown") != null
                                ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                        identityNames.put(u.get("id").toString(), name);
                    });
        }

        // Group contributions by member, summing amounts
        Map<UUID, MeetingResponseModels.MemberCollectionEntry> byMember = new java.util.LinkedHashMap<>();
        for (MeetingContribution c : todayContributions) {
            Member m = c.getMember();
            String name = identityNames.getOrDefault(m.getIdentityUserId(), m.getFullName());
            byMember.merge(m.getId(),
                    new MeetingResponseModels.MemberCollectionEntry(
                            m.getId(), m.getIdentityUserId(), name, c.getAmount()),
                    (existing, incoming) -> new MeetingResponseModels.MemberCollectionEntry(
                            existing.memberId(), existing.identityUserId(), existing.memberName(),
                            existing.amountToday().add(incoming.amountToday())));
        }

        List<MeetingResponseModels.MemberCollectionEntry> members = new java.util.ArrayList<>(byMember.values());
        BigDecimal total = members.stream()
                .map(MeetingResponseModels.MemberCollectionEntry::amountToday)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MeetingResponseModels.CollectedTodayDetailResponse(
                meetingId,
                today.toString(),
                total,
                members
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.CollectedTodayDetailResponse getCollectedByDate(UUID meetingId,
                                                                                 CollectedTodayRequest req) {
        Meeting meeting = assertMeetingExists(meetingId);
        LocalDate date = (req != null && req.date() != null) ? req.date() : LocalDate.now(ZoneId.systemDefault());
        Instant from = date.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant to   = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1);

        List<MeetingContribution> contributions =
                contributionRepository.findByMeeting_IdAndCreatedAtBetween(meetingId, from, to);

        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;
        Map<String, String> identityNames = new java.util.HashMap<>();
        if (tenantId != null) {
            identityServerClient.fetchUsersByTenant(tenantId).stream()
                    .filter(u -> u.get("id") != null)
                    .forEach(u -> {
                        String name = u.getOrDefault("fullName", "Unknown") != null
                                ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                        identityNames.put(u.get("id").toString(), name);
                    });
        }

        Map<UUID, MeetingResponseModels.MemberCollectionEntry> byMember = new java.util.LinkedHashMap<>();
        for (MeetingContribution c : contributions) {
            Member m = c.getMember();
            String name = identityNames.getOrDefault(m.getIdentityUserId(), m.getFullName());
            byMember.merge(m.getId(),
                    new MeetingResponseModels.MemberCollectionEntry(
                            m.getId(), m.getIdentityUserId(), name, c.getAmount()),
                    (existing, incoming) -> new MeetingResponseModels.MemberCollectionEntry(
                            existing.memberId(), existing.identityUserId(), existing.memberName(),
                            existing.amountToday().add(incoming.amountToday())));
        }

        List<MeetingResponseModels.MemberCollectionEntry> members = new java.util.ArrayList<>(byMember.values());
        BigDecimal total = members.stream()
                .map(MeetingResponseModels.MemberCollectionEntry::amountToday)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new MeetingResponseModels.CollectedTodayDetailResponse(
                meetingId,
                date.toString(),
                total,
                members
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingAttendanceListResponse getAttendance(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        List<com.shebaledger.core.entity.MeetingAttendance> records =
                attendanceRepository.findByMeeting_Id(meetingId);

        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;
        Map<String, String> identityNames = new java.util.HashMap<>();
        if (tenantId != null) {
            identityServerClient.fetchUsersByTenant(tenantId).stream()
                    .filter(u -> u.get("id") != null)
                    .forEach(u -> {
                        String name = u.getOrDefault("fullName", "Unknown") != null
                                ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                        identityNames.put(u.get("id").toString(), name);
                    });
        }

        List<MeetingResponseModels.AttendanceEntry> entries = records.stream()
                .map(a -> {
                    Member m = a.getMember();
                    String name = identityNames.getOrDefault(m.getIdentityUserId(), m.getFullName());
                    return new MeetingResponseModels.AttendanceEntry(
                            a.getId(),
                            m.getId(),
                            m.getIdentityUserId(),
                            name,
                            a.getStatus(),
                            a.getMarkedBy(),
                            a.getCreatedAt()
                    );
                })
                .toList();

        long totalPresent = entries.stream()
                .filter(e -> e.status() == com.shebaledger.core.entity.MeetingAttendance.AttendanceStatus.PRESENT)
                .count();
        long totalLate = entries.stream()
                .filter(e -> e.status() == com.shebaledger.core.entity.MeetingAttendance.AttendanceStatus.LATE)
                .count();
        long totalAbsent = entries.stream()
                .filter(e -> e.status() == com.shebaledger.core.entity.MeetingAttendance.AttendanceStatus.ABSENT)
                .count();

        return new MeetingResponseModels.MeetingAttendanceListResponse(
                meetingId,
                entries,
                totalPresent,
                totalLate,
                totalAbsent,
                entries.size()
        );
    }

    @Transactional(readOnly = true)
    public List<MeetingResponseModels.AvailableMeetingResponse> getAvailableMeetings(UUID groupId) {
        List<Meeting> meetings = groupId != null
                ? meetingRepository.findByGroup_IdOrderByStartedAtDesc(groupId)
                : meetingRepository.findAllByOrderByStartedAtDesc();
        return meetings.stream()
                .map(this::toAvailableMeeting)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<MeetingResponseModels.AvailableMeetingResponse> getClosedMeetings(UUID groupId) {
        List<Meeting> meetings = groupId != null
                ? meetingRepository.findByGroup_IdAndStatusOrderByStartedAtDesc(groupId, Meeting.MeetingStatus.CLOSED)
                : meetingRepository.findByStatusOrderByStartedAtDesc(Meeting.MeetingStatus.CLOSED);
        return meetings.stream()
                .map(this::toAvailableMeeting)
                .toList();
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingContributionsListResponse getContributions(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        List<MeetingContribution> contributions = contributionRepository.findByMeeting_Id(meetingId);

        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;

        Map<String, String> identityNames = new java.util.HashMap<>();
        if (tenantId != null) {
            identityServerClient.fetchUsersByTenant(tenantId).stream()
                    .filter(u -> u.get("id") != null)
                    .forEach(u -> {
                        String name = u.getOrDefault("fullName", "Unknown") != null
                                ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                        identityNames.put(u.get("id").toString(), name);
                    });
        }

        List<MeetingResponseModels.ContributionEntry> entries = contributions.stream()
                .map(c -> {
                    Member m = c.getMember();
                    String name = identityNames.getOrDefault(m.getIdentityUserId(), m.getFullName());
                    return new MeetingResponseModels.ContributionEntry(
                            c.getId(),
                            m.getId(),
                            m.getIdentityUserId(),
                            name,
                            c.getAmount(),
                            c.getShares(),
                            c.getCreatedAt()
                    );
                })
                .toList();

        BigDecimal totalAmount = contributionRepository.sumAmountByMeeting(meetingId);
        BigDecimal totalShares = contributionRepository.sumSharesByMeeting(meetingId);

        return new MeetingResponseModels.MeetingContributionsListResponse(meetingId, entries, totalAmount, totalShares);
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingProcessedLoansResponse getLoansProcessed(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        List<Loan> loans = loanRepository.findByMeeting_Id(meetingId);

        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;

        Map<String, String> identityNames = new java.util.HashMap<>();
        if (tenantId != null) {
            identityServerClient.fetchUsersByTenant(tenantId).stream()
                    .filter(u -> u.get("id") != null)
                    .forEach(u -> {
                        String name = u.getOrDefault("fullName", "Unknown") != null
                                ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                        identityNames.put(u.get("id").toString(), name);
                    });
        }

        List<MeetingResponseModels.ProcessedLoanEntry> entries = loans.stream()
                .map(l -> {
                    Member m = l.getMember();
                    String name = identityNames.getOrDefault(m.getIdentityUserId(), m.getFullName());
                    return new MeetingResponseModels.ProcessedLoanEntry(
                            l.getId(),
                            m.getId(),
                            m.getIdentityUserId(),
                            name,
                            l.getPrincipal(),
                            l.getRiskScore(),
                            toRiskBand(l.getRiskScore()),
                            l.getStatus().name(),
                            l.getDueDate(),
                            l.getCreatedAt()
                    );
                })
                .toList();

        return new MeetingResponseModels.MeetingProcessedLoansResponse(meetingId, entries, entries.size());
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingLoanAnalyticsResponse getMeetingLoanAnalytics(UUID meetingId) {
        assertMeetingExists(meetingId);
        List<Loan> loans = loanRepository.findByMeeting_Id(meetingId);

        List<MeetingResponseModels.MeetingLoanBorrowerEntry> borrowers = loans.stream()
                .map(l -> {
                    Member m = l.getMember();
                    BigDecimal repaid = l.getAmountRepaid() != null ? l.getAmountRepaid() : BigDecimal.ZERO;
                    BigDecimal outstanding = l.getPrincipal().subtract(repaid).max(BigDecimal.ZERO);
                    return new MeetingResponseModels.MeetingLoanBorrowerEntry(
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

        return new MeetingResponseModels.MeetingLoanAnalyticsResponse(
                meetingId,
                borrowers,
                borrowers.size(),
                totalPrincipal,
                totalOutstanding,
                totalRepaid
        );
    }

    @Transactional
    public MeetingResponseModels.MeetingLifecycleResponse editMeeting(UUID meetingId, EditMeetingRequest req) {
        Meeting meeting = assertMeetingExists(meetingId);
        if (meeting.getStatus() != Meeting.MeetingStatus.OPEN) {
            throw new IllegalStateException("Only open meetings can be edited");
        }
        meeting.setConfirmationMessage(req.confirmationMessage().trim());
        Meeting saved = meetingRepository.save(meeting);
        return new MeetingResponseModels.MeetingLifecycleResponse(
                saved.getId(),
                saved.getStatus().name(),
                "Meeting updated",
                Instant.now()
        );
    }

    @Transactional
    public MeetingResponseModels.MeetingLoanProcessingResponse processLoan(UUID meetingId,
                                                                           MeetingLoanProcessingRequest req) {
        Meeting meeting = getOpenMeeting(meetingId);
        Member member = memberRepository.findByIdentityUserId(req.id().toString())
                .orElseGet(() -> autoRegisterMemberFromIdentityServer(req.id().toString(), meeting));
        if (!member.getGroup().getId().equals(meeting.getGroup().getId())) {
            throw new IllegalArgumentException("Member is not in this meeting's group");
        }

        // Issue 10: null-safe fallback — getConsistencyScore() can be null
        java.util.Optional<Integer> isScore = identityServerClient.fetchMemberCreditScore(member.getIdentityUserId());
        Integer riskScore = isScore.orElseGet(() ->
                member.getConsistencyScore() != null ? member.getConsistencyScore() : 50);

        // Issue 14: record the actual source so the audit trail is truthful
        String riskSource = isScore.isPresent() ? "IDENTITY_SERVER" : "LOCAL_CONSISTENCY_SCORE";

        // Issue 11: HIGH risk loans require manual review instead of immediate activation
        String riskBand = toRiskBand(riskScore);
        Loan.LoanStatus initialStatus = "HIGH".equals(riskBand)
                ? Loan.LoanStatus.PENDING
                : Loan.LoanStatus.ACTIVE;

        Loan loan = new Loan();
        loan.setMember(member);
        loan.setMeeting(meeting);
        loan.setPrincipal(req.principal());
        loan.setDueDate(req.dueDate());
        loan.setStatus(initialStatus);
        loan.setRiskScore(riskScore);
        loan.setRiskJustification("Source: " + riskSource);
        Loan saved = loanRepository.save(loan);

        return new MeetingResponseModels.MeetingLoanProcessingResponse(
                saved.getId(),
                member.getId(),
                saved.getPrincipal(),
                riskScore,
                riskBand,
                riskSource
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingAccordionResponse getAccordion(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        UUID groupId = meeting.getGroup().getId();

        UUID tenantId = meeting.getGroup().getLocation() != null
                ? meeting.getGroup().getLocation().getTenantId() : null;

        if (tenantId != null) {
            List<Map<String, Object>> allIsUsers = identityServerClient.fetchUsersByTenant(tenantId);
            String tenantIdStr = tenantId.toString();
            List<Map<String, Object>> tenantUsers = allIsUsers.stream()
                    .filter(u -> {
                        Object t = u.get("tenantId");
                        return t != null && tenantIdStr.equals(t.toString());
                    })
                    .toList();

            if (!tenantUsers.isEmpty()) {
                List<MemberRepository.MemberAccordionTotals> totals =
                        memberRepository.findAccordionTotalsByGroupIdAndMeetingId(groupId, meetingId);
                Map<String, MemberRepository.MemberAccordionTotals> localByIdentityId = totals.stream()
                        .filter(t -> t.getIdentityUserId() != null)
                        .collect(Collectors.toMap(MemberRepository.MemberAccordionTotals::getIdentityUserId,
                                Function.identity(), (a, b) -> a));

                List<String> isUserIds = tenantUsers.stream()
                        .filter(u -> u.get("id") != null)
                        .map(u -> u.get("id").toString())
                        .toList();
                Map<String, Integer> creditScores = identityServerClient.fetchMemberCreditScoresBatch(isUserIds);

                List<MeetingResponseModels.MemberAccordionResponse> rows = tenantUsers.stream()
                        .filter(u -> u.get("id") != null)
                        .map(u -> {
                            String isUserId = u.get("id").toString();
                            MemberRepository.MemberAccordionTotals local = localByIdentityId.get(isUserId);
                            String fullName = u.getOrDefault("fullName", "Unknown") != null
                                    ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                            Integer consistencyScore = local != null ? local.getConsistencyScore() : null;
                            Integer risk = creditScores.getOrDefault(isUserId, consistencyScore);
                            BigDecimal contribution = local != null && local.getTotalContribution() != null
                                    ? local.getTotalContribution() : BigDecimal.ZERO;
                            long activeLoans = local != null && local.getActiveLoanCount() != null
                                    ? local.getActiveLoanCount() : 0L;
                            return new MeetingResponseModels.MemberAccordionResponse(
                                    local != null ? local.getMemberId() : null,
                                    fullName,
                                    contribution,
                                    risk,
                                    toRiskBand(risk),
                                    activeLoans
                            );
                        })
                        .toList();

                return new MeetingResponseModels.MeetingAccordionResponse(meetingId, rows);
            }
        }

        // Fallback: local members only
        List<MemberRepository.MemberAccordionTotals> totals =
                memberRepository.findAccordionTotalsByGroupIdAndMeetingId(groupId, meetingId);
        List<String> identityUserIds = totals.stream()
                .map(MemberRepository.MemberAccordionTotals::getIdentityUserId)
                .filter(java.util.Objects::nonNull)
                .toList();
        Map<String, Integer> creditScores = identityServerClient.fetchMemberCreditScoresBatch(identityUserIds);

        List<MeetingResponseModels.MemberAccordionResponse> rows = totals.stream()
                .map(member -> {
                    Integer risk = creditScores.getOrDefault(member.getIdentityUserId(), member.getConsistencyScore());
                    long activeLoans = member.getActiveLoanCount() != null ? member.getActiveLoanCount() : 0L;
                    BigDecimal contribution = member.getTotalContribution() != null ? member.getTotalContribution() : BigDecimal.ZERO;
                    return new MeetingResponseModels.MemberAccordionResponse(
                            member.getMemberId(),
                            member.getFullName(),
                            contribution,
                            risk,
                            toRiskBand(risk),
                            activeLoans
                    );
                })
                .toList();

        return new MeetingResponseModels.MeetingAccordionResponse(meetingId, rows);
    }

    @Transactional
    public MeetingResponseModels.MeetingAttendanceResponse markAttendance(UUID meetingId,
                                                                          MeetingAttendanceRequest req,
                                                                          String actorId) {
        Meeting meeting = getOpenMeeting(meetingId);
        String identityUserId = req.id().toString();
        Member member = memberRepository.findByIdentityUserId(identityUserId)
                .orElseGet(() -> autoRegisterMemberFromIdentityServer(identityUserId, meeting));
        if (!member.getGroup().getId().equals(meeting.getGroup().getId())) {
            throw new IllegalArgumentException("Member is not in this meeting's group");
        }

        MeetingAttendance attendance = attendanceRepository.findByMeeting_IdAndMember_Id(meetingId, member.getId())
                .orElseGet(MeetingAttendance::new);
        attendance.setMeeting(meeting);
        attendance.setMember(member);
        attendance.setStatus(req.status());
        attendance.setMarkedBy(actorId);
        MeetingAttendance saved = attendanceRepository.save(attendance);

        return new MeetingResponseModels.MeetingAttendanceResponse(
                meetingId,
                member.getId(),
                member.getIdentityUserId(),
                saved.getStatus()
        );
    }

    @Transactional
    public MeetingResponseModels.BulkAttendanceResponse markAttendances(UUID meetingId,
                                                                        BulkAttendanceRequest req,
                                                                        String actorId) {
        Meeting meeting = getOpenMeeting(meetingId);
        VSLAGroup group = meeting.getGroup();

        List<MeetingResponseModels.AttendanceSavedEntry> saved = new java.util.ArrayList<>();

        for (MeetingAttendanceRequest entry : req.attendances()) {
            String identityUserId = entry.id().toString();
            Member member = memberRepository.findByIdentityUserId(identityUserId)
                    .orElseGet(() -> autoRegisterMemberFromIdentityServer(identityUserId, meeting));

            if (!member.getGroup().getId().equals(group.getId())) {
                throw new IllegalArgumentException(
                        "Member " + identityUserId + " is not in this meeting's group");
            }

            MeetingAttendance attendance = attendanceRepository
                    .findByMeeting_IdAndMember_Id(meetingId, member.getId())
                    .orElseGet(MeetingAttendance::new);

            attendance.setMeeting(meeting);
            attendance.setMember(member);
            attendance.setStatus(entry.status());
            attendance.setMarkedBy(actorId);
            attendanceRepository.save(attendance);

            saved.add(new MeetingResponseModels.AttendanceSavedEntry(
                    member.getId(),
                    member.getIdentityUserId(),
                    member.getFullName(),
                    entry.status()
            ));
        }

        List<MeetingAttendance> all = attendanceRepository.findByMeeting_Id(meetingId);
        long totalPresent = all.stream().filter(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.PRESENT).count();
        long totalLate    = all.stream().filter(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.LATE).count();
        long totalAbsent  = all.stream().filter(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.ABSENT).count();

        return new MeetingResponseModels.BulkAttendanceResponse(
                meetingId, saved, totalPresent, totalLate, totalAbsent);
    }

    @Transactional
    public MeetingResponseModels.InitiateShareoutResponse initiateShareout(UUID meetingId, String actorId) {
        Meeting meeting = getOpenMeeting(meetingId);
        VSLAGroup group = meeting.getGroup();
        BigDecimal shareValue = group.getShareValue();
        UUID groupId = group.getId();

        UUID tenantId = group.getLocation() != null ? group.getLocation().getTenantId() : null;

        // Build member list — IS-first, local fallback
        List<Map<String, Object>> isUsers = tenantId != null
                ? identityServerClient.fetchUsersByTenant(tenantId).stream()
                        .filter(u -> {
                            Object t = u.get("tenantId");
                            return t != null && tenantId.toString().equals(t.toString());
                        }).toList()
                : List.of();

        // Always need local records for financial data and transaction creation
        Map<String, Member> localByIdentityId = memberRepository.findByGroup_Id(groupId).stream()
                .collect(Collectors.toMap(Member::getIdentityUserId, Function.identity(), (a, b) -> a));

        Instant now = Instant.now();
        List<MeetingResponseModels.ShareoutMemberPayout> payouts;

        if (!isUsers.isEmpty()) {
            payouts = isUsers.stream()
                    .filter(u -> u.get("id") != null)
                    .map(u -> {
                        String isUserId = u.get("id").toString();
                        Member local = localByIdentityId.get(isUserId);
                        String fullName = u.getOrDefault("fullName", "Unknown") != null
                                ? u.getOrDefault("fullName", "Unknown").toString() : "Unknown";
                        BigDecimal shares = local != null ? local.getTotalShares() : BigDecimal.ZERO;
                        BigDecimal payout = shares.multiply(shareValue);

                        if (local != null && shares.compareTo(BigDecimal.ZERO) > 0) {
                            transactionRepository.save(Transaction.builder()
                                    .group(group).member(local).meeting(meeting)
                                    .amount(payout).type(Transaction.TransactionType.SHARE_OUT)
                                    .transactionTimestamp(now).originDevice("MEETING_API").build());
                            local.setTotalShares(BigDecimal.ZERO);
                            local.setTotalSavings(BigDecimal.ZERO);
                            memberRepository.save(local);
                        }

                        return new MeetingResponseModels.ShareoutMemberPayout(
                                local != null ? local.getId() : null,
                                isUserId, fullName, shares, shareValue, payout);
                    }).toList();
        } else {
            payouts = memberRepository.findByGroup_Id(groupId).stream()
                    .map(m -> {
                        BigDecimal payout = m.getTotalShares().multiply(shareValue);
                        if (m.getTotalShares().compareTo(BigDecimal.ZERO) > 0) {
                            transactionRepository.save(Transaction.builder()
                                    .group(group).member(m).meeting(meeting)
                                    .amount(payout).type(Transaction.TransactionType.SHARE_OUT)
                                    .transactionTimestamp(now).originDevice("MEETING_API").build());
                            m.setTotalShares(BigDecimal.ZERO);
                            m.setTotalSavings(BigDecimal.ZERO);
                            memberRepository.save(m);
                        }
                        return new MeetingResponseModels.ShareoutMemberPayout(
                                m.getId(), m.getIdentityUserId(), m.getFullName(),
                                m.getTotalShares(), shareValue, payout);
                    }).toList();
        }

        BigDecimal totalDistributed = payouts.stream()
                .map(MeetingResponseModels.ShareoutMemberPayout::payout)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Reset group capital and close the meeting
        group.setTotalCapital(BigDecimal.ZERO);
        groupRepository.save(group);
        regionalDistributionService.refreshAfterGroupChange();

        meeting.setStatus(Meeting.MeetingStatus.CLOSED);
        meeting.setClosedAt(now);
        meetingRepository.save(meeting);

        return new MeetingResponseModels.InitiateShareoutResponse(
                meetingId, groupId, shareValue, totalDistributed, now, payouts);
    }

    @Transactional
    public Map<String, Object> closeMeeting(UUID meetingId) {
        Meeting meeting = getOpenMeeting(meetingId);
        meeting.setStatus(Meeting.MeetingStatus.CLOSED);
        meeting.setClosedAt(Instant.now());
        meetingRepository.save(meeting);
        return Map.of("meetingId", meetingId, "status", "CLOSED", "closedAt", meeting.getClosedAt());
    }

    @Transactional
    public MeetingResponseModels.MeetingLifecycleResponse cancelMeeting(UUID meetingId) {
        Meeting meeting = getOpenMeeting(meetingId);
        meeting.setStatus(Meeting.MeetingStatus.CANCELLED);
        meeting.setClosedAt(Instant.now());
        Meeting saved = meetingRepository.save(meeting);
        return new MeetingResponseModels.MeetingLifecycleResponse(
                saved.getId(),
                saved.getStatus().name(),
                "Meeting cancelled",
                saved.getClosedAt()
        );
    }

    @Transactional
    public MeetingResponseModels.MeetingLifecycleResponse deleteMeeting(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        if (contributionRepository.countByMeeting_Id(meetingId) > 0 || attendanceRepository.countByMeeting_Id(meetingId) > 0) {
            throw new IllegalStateException("Cannot delete a meeting with contributions or attendance records");
        }
        meetingRepository.delete(meeting);
        return new MeetingResponseModels.MeetingLifecycleResponse(
                meetingId,
                "DELETED",
                "Meeting deleted",
                Instant.now()
        );
    }

    private Meeting getOpenMeeting(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        if (meeting.getStatus() == Meeting.MeetingStatus.CANCELLED) {
            throw new IllegalStateException("Meeting is cancelled");
        }
        if (meeting.getStatus() == Meeting.MeetingStatus.CLOSED) {
            throw new IllegalStateException("Meeting is already closed");
        }
        if (meeting.getStatus() != Meeting.MeetingStatus.OPEN) {
            throw new IllegalStateException("Meeting is not open");
        }
        return meeting;
    }

    private Meeting assertMeetingExists(UUID meetingId) {
        return meetingRepository.findById(meetingId)
                .orElseThrow(() -> new EntityNotFoundException("Meeting not found"));
    }

    private MeetingResponseModels.MeetingMemberView toMeetingMemberView(Member member) {
        return new MeetingResponseModels.MeetingMemberView(
                member.getId(),
                member.getIdentityUserId(),
                member.getFullName(),
                inferRole(member.getFullName()),
                member.getTotalSavings(),
                member.getTotalShares()
        );
    }

    private String inferRole(String fullName) {
        String value = fullName != null ? fullName.toLowerCase(Locale.ROOT) : "";
        if (value.contains("chair")) {
            return "CHAIRPERSON";
        }
        if (value.contains("secret")) {
            return "SECRETARY";
        }
        if (value.contains("treas")) {
            return "TREASURER";
        }
        return "MEMBER";
    }

    private String toRiskBand(Integer score) {
        if (score == null) return "UNKNOWN";
        if (score >= 75)   return "LOW";
        if (score >= 50)   return "MEDIUM";
        if (score >= 25)   return "FAIR";
        return "HIGH";
    }

    private MeetingResponseModels.AvailableMeetingResponse toAvailableMeeting(Meeting meeting) {
        VSLAGroup group = meeting.getGroup();
        return new MeetingResponseModels.AvailableMeetingResponse(
                meeting.getId(),
                group.getId(),
                group.getGroupName(),
                meeting.getStatus().name(),
                meeting.getConfirmationMessage(),
                meeting.getStartedAt(),
                meeting.getClosedAt()
        );
    }

    /**
     * Fetches the IS user and creates a local Member stub so that attendance
     * can be recorded for users who exist in IS but not yet in the local DB.
     * The stub is assigned to the meeting's group and uses a placeholder phone
     * number derived from the identity user id.
     */
    private Member autoRegisterMemberFromIdentityServer(String identityUserId, Meeting meeting) {
        // Try direct user lookup first
        java.util.Optional<Map<String, Object>> isUserOpt =
                identityServerClient.getUserById(identityUserId);

        // Fallback: scan the tenant's user list when direct lookup is unavailable
        if (isUserOpt.isEmpty()) {
            UUID tenantId = meeting.getGroup().getLocation() != null
                    ? meeting.getGroup().getLocation().getTenantId() : null;
            if (tenantId != null) {
                isUserOpt = identityServerClient.fetchUsersByTenant(tenantId).stream()
                        .filter(u -> u.get("id") != null && identityUserId.equals(u.get("id").toString()))
                        .findFirst();
            }
        }

        Map<String, Object> isUser = isUserOpt.orElseThrow(() ->
                new EntityNotFoundException("No member found for identity id: " + identityUserId));

        String fullName = isUser.getOrDefault("fullName", "Unknown") != null
                ? isUser.getOrDefault("fullName", "Unknown").toString() : "Unknown";

        // Placeholder phone — max 20 chars, unique per identity user id
        String phone = "IS" + identityUserId.replace("-", "").substring(0, 18);

        Member stub = Member.builder()
                .identityUserId(identityUserId)
                .fullName(fullName)
                .phoneNumber(phone)
                .group(meeting.getGroup())
                .status(Member.MemberStatus.ACTIVE)
                .build();

        return memberRepository.save(stub);
    }

    /**
     * Fetches all users belonging to {@code tenantId} from the Identity Server
     * and maps them to MeetingMemberView.
     *
     * The service account has global-admin privileges so the IS may return
     * users from every tenant.  We filter strictly by the user's own
     * {@code tenantId} field so only members of the requested tenant appear.
     *
     * Local Member records (savings, shares) are used for enrichment when
     * available.  A user without a local record is still included — their
     * financial fields just show zero until they are synced.
     *
     * Falls back to the local member table only when the IS call returns nothing.
     */
    private List<MeetingResponseModels.MeetingMemberView> buildMemberViewsFromIdentityServer(
            UUID tenantId, UUID groupId) {

        List<Map<String, Object>> allIsUsers = identityServerClient.fetchUsersByTenant(tenantId);

        if (allIsUsers.isEmpty()) {
            return memberRepository.findByGroup_Id(groupId).stream()
                    .map(this::toMeetingMemberView)
                    .toList();
        }

        // Keep only users whose own tenantId field matches the requested tenant.
        String tenantIdStr = tenantId.toString();
        List<Map<String, Object>> tenantUsers = allIsUsers.stream()
                .filter(user -> {
                    Object userTenantId = user.get("tenantId");
                    return userTenantId != null && tenantIdStr.equals(userTenantId.toString());
                })
                .toList();

        // Build an enrichment index: identityUserId → local Member (savings/shares).
        Map<String, Member> localByIdentityId = memberRepository.findByGroup_Id(groupId).stream()
                .collect(Collectors.toMap(Member::getIdentityUserId, Function.identity(), (a, b) -> a));

        return tenantUsers.stream()
                .filter(user -> user.get("id") != null)
                .map(user -> {
                    String isUserId = user.get("id").toString();
                    Member local    = localByIdentityId.get(isUserId);

                    String fullName = user.getOrDefault("fullName", "Unknown") != null
                            ? user.getOrDefault("fullName", "Unknown").toString()
                            : "Unknown";

                    return new MeetingResponseModels.MeetingMemberView(
                            local != null ? local.getId()           : null,
                            isUserId,
                            fullName,
                            inferRoleFromIdentityUser(user),
                            local != null ? local.getTotalSavings() : BigDecimal.ZERO,
                            local != null ? local.getTotalShares()  : BigDecimal.ZERO);
                })
                .toList();
    }

    /**
     * Resolves a role label from the Identity Server user map.
     * Uses the {@code roles} list when present; falls back to name-based
     * inference for backward compatibility.
     */
    private String inferRoleFromIdentityUser(Map<String, Object> isUser) {
        Object roles = isUser.get("roles");
        if (roles instanceof List<?> roleList) {
            for (Object r : roleList) {
                if (r == null) continue;
                String rs = r.toString().toUpperCase(Locale.ROOT);
                if (rs.contains("CHAIRPERSON")) return "CHAIRPERSON";
                if (rs.contains("SECRETARY"))   return "SECRETARY";
                if (rs.contains("TREASURER"))   return "TREASURER";
            }
        }
        Object fullName = isUser.get("fullName");
        return fullName != null ? inferRole(fullName.toString()) : "MEMBER";
    }
}

