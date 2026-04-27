package com.shebaledger.core.service;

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

    public MeetingManagementService(MeetingRepository meetingRepository,
                                    MeetingContributionRepository contributionRepository,
                                    MeetingAttendanceRepository attendanceRepository,
                                    MemberRepository memberRepository,
                                    VSLAGroupRepository groupRepository,
                                    LoanRepository loanRepository,
                                    TransactionRepository transactionRepository,
                                    IdentityServerClient identityServerClient,
                                    CommunicationService communicationService) {
        this.meetingRepository = meetingRepository;
        this.contributionRepository = contributionRepository;
        this.attendanceRepository = attendanceRepository;
        this.memberRepository = memberRepository;
        this.groupRepository = groupRepository;
        this.loanRepository = loanRepository;
        this.transactionRepository = transactionRepository;
        this.identityServerClient = identityServerClient;
        this.communicationService = communicationService;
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
        List<MeetingResponseModels.MeetingMemberView> members = memberRepository.findByGroup_Id(group.getId()).stream()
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
        Member member = memberRepository.findById(req.memberId())
                .orElseThrow(() -> new EntityNotFoundException("Member not found"));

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
        BigDecimal shareValue = meeting.getGroup().getShareValue();
        List<MeetingResponseModels.MemberShareoutResponse> members = memberRepository.findByGroup_Id(meeting.getGroup().getId())
                .stream()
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
    public MeetingResponseModels.MeetingCollectedTodayResponse getCollectedToday(UUID meetingId) {
        assertMeetingExists(meetingId);
        LocalDate today = LocalDate.now(ZoneId.systemDefault());
        Instant from = today.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant to = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().minusMillis(1);
        BigDecimal total = contributionRepository.sumAmountByMeetingAndDateRange(meetingId, from, to);
        return new MeetingResponseModels.MeetingCollectedTodayResponse(meetingId, total);
    }

    @Transactional(readOnly = true)
    public List<MeetingResponseModels.AvailableMeetingResponse> getAvailableMeetings(UUID groupId) {
        List<Meeting> meetings = groupId != null
                ? meetingRepository.findByGroup_IdAndStatusOrderByStartedAtDesc(groupId, Meeting.MeetingStatus.OPEN)
                : meetingRepository.findByStatusOrderByStartedAtDesc(Meeting.MeetingStatus.OPEN);
        return meetings.stream()
                .map(this::toAvailableMeeting)
                .toList();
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
        Member member = memberRepository.findById(req.memberId())
                .orElseThrow(() -> new EntityNotFoundException("Member not found"));
        if (!member.getGroup().getId().equals(meeting.getGroup().getId())) {
            throw new IllegalArgumentException("Member is not in this meeting's group");
        }

        Integer riskScore = identityServerClient.fetchMemberCreditScore(member.getIdentityUserId())
                .orElse(member.getConsistencyScore());

        Loan loan = new Loan();
        loan.setMember(member);
        loan.setPrincipal(req.principal());
        loan.setDueDate(req.dueDate());
        loan.setStatus(Loan.LoanStatus.ACTIVE);
        loan.setRiskScore(riskScore);
        loan.setRiskJustification("Credit score from identity server");
        Loan saved = loanRepository.save(loan);

        return new MeetingResponseModels.MeetingLoanProcessingResponse(
                saved.getId(),
                member.getId(),
                saved.getPrincipal(),
                riskScore,
                toRiskBand(riskScore),
                "IDENTITY_SERVER"
        );
    }

    @Transactional(readOnly = true)
    public MeetingResponseModels.MeetingAccordionResponse getAccordion(UUID meetingId) {
        Meeting meeting = assertMeetingExists(meetingId);
        UUID groupId = meeting.getGroup().getId();
        
        // BATCH OPTIMIZATION: Fetch all data for all members at once, not N times
        List<Member> members = memberRepository.findByGroup_Id(groupId);
        
        // 1. Fetch all contributions for this meeting in one query, indexed by member ID
        List<Map<String, Object>> contributionsByMember = contributionRepository.sumAmountByMeetingGroupedByMember(meetingId);
        Map<UUID, BigDecimal> contributionMap = new java.util.HashMap<>();
        for (Map<String, Object> row : contributionsByMember) {
            Object memberIdObj = row.get("memberId");
            Object amountObj = row.get("totalAmount");
            if (memberIdObj != null && amountObj != null) {
                UUID memberId = (UUID) memberIdObj;
                BigDecimal amount = amountObj instanceof BigDecimal ? 
                    (BigDecimal) amountObj : new BigDecimal(amountObj.toString());
                contributionMap.put(memberId, amount);
            }
        }
        
        // 2. Fetch all active/overdue loans for the group in one query
        List<Loan> loans = loanRepository.findActiveOrOverdueByGroupId(groupId);
        Map<UUID, Long> loanCountMap = new java.util.HashMap<>();
        for (Loan loan : loans) {
            loanCountMap.put(loan.getMember().getId(), 
                loanCountMap.getOrDefault(loan.getMember().getId(), 0L) + 1);
        }
        
        // 3. Batch-fetch credit scores from Identity Server in a single HTTP request
        List<String> identityUserIds = members.stream()
                .map(Member::getIdentityUserId)
                .filter(java.util.Objects::nonNull)
                .toList();
        Map<String, Integer> creditScores = identityServerClient.fetchMemberCreditScoresBatch(identityUserIds);
        
        List<MeetingResponseModels.MemberAccordionResponse> rows = members.stream()
                .map(member -> {
                    // Use batch-fetched score or fall back to local consistency score
                    Integer risk = creditScores.getOrDefault(member.getIdentityUserId(), member.getConsistencyScore());
                    long activeLoans = loanCountMap.getOrDefault(member.getId(), 0L);
                    BigDecimal contribution = contributionMap.getOrDefault(member.getId(), BigDecimal.ZERO);
                    
                    return new MeetingResponseModels.MemberAccordionResponse(
                            member.getId(),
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
        Member member = memberRepository.findByIdentityUserId(req.identityUserId())
                .orElseThrow(() -> new EntityNotFoundException("Member identity not found"));
        if (!member.getGroup().getId().equals(meeting.getGroup().getId())) {
            throw new IllegalArgumentException("Identity member is not in this meeting's group");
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
        if (score == null) {
            return "UNKNOWN";
        }
        if (score >= 75) {
            return "LOW";
        }
        if (score >= 45) {
            return "MEDIUM";
        }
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
}

