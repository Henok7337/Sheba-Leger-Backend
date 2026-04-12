package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.CloseMeetingRequest;
import com.shebaledger.core.dto.request.MeetingAttendanceRequest;
import com.shebaledger.core.dto.request.MeetingContributionRequest;
import com.shebaledger.core.dto.request.MeetingLoanProcessRequest;
import com.shebaledger.core.dto.request.StartMeetingRequest;
import com.shebaledger.core.entity.Loan;
import com.shebaledger.core.entity.MeetingAttendance;
import com.shebaledger.core.entity.MeetingSession;
import com.shebaledger.core.entity.Member;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.entity.VSLAGroup;
import com.shebaledger.core.repository.LoanRepository;
import com.shebaledger.core.repository.MeetingAttendanceRepository;
import com.shebaledger.core.repository.MeetingSessionRepository;
import com.shebaledger.core.repository.MemberRepository;
import com.shebaledger.core.repository.TransactionRepository;
import com.shebaledger.core.repository.VSLAGroupRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class MeetingManagementService {

    private static final String MEETING_MARKER_PREFIX = "MEETING:";

    private final MeetingSessionRepository meetingRepo;
    private final MeetingAttendanceRepository attendanceRepo;
    private final VSLAGroupRepository groupRepo;
    private final MemberRepository memberRepo;
    private final TransactionRepository txRepo;
    private final LoanRepository loanRepo;
    private final AuditService auditService;

    public MeetingManagementService(MeetingSessionRepository meetingRepo,
                                    MeetingAttendanceRepository attendanceRepo,
                                    VSLAGroupRepository groupRepo,
                                    MemberRepository memberRepo,
                                    TransactionRepository txRepo,
                                    LoanRepository loanRepo,
                                    AuditService auditService) {
        this.meetingRepo = meetingRepo;
        this.attendanceRepo = attendanceRepo;
        this.groupRepo = groupRepo;
        this.memberRepo = memberRepo;
        this.txRepo = txRepo;
        this.loanRepo = loanRepo;
        this.auditService = auditService;
    }

    public Map<String, Object> getStartConfirmation(UUID groupId) {
        VSLAGroup group = getGroupOrThrow(groupId);
        List<Member> members = memberRepo.findByGroup_Id(groupId);

        Map<String, Object> result = new HashMap<>();
        result.put("popupTitle", "Start Meeting Confirmation");
        result.put("popupMessage", "Are you sure you want to start this meeting now?");
        result.put("groupId", group.getId());
        result.put("groupName", group.getGroupName());
        result.put("members", members.stream().map(this::toMemberRow).toList());
        return result;
    }

    @Transactional
    public Map<String, Object> startMeeting(StartMeetingRequest req, String actorId) {
        if (Boolean.FALSE.equals(req.confirmStart())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Meeting start requires confirmation.");
        }

        VSLAGroup group = getGroupOrThrow(req.groupId());
        meetingRepo.findFirstByGroup_IdAndStatusOrderByStartedAtDesc(group.getId(), MeetingSession.MeetingStatus.IN_PROGRESS)
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An active meeting already exists for this group.");
                });

        Member secretary = resolveOptionalMember(group.getId(), req.secretaryMemberId());
        Member chairperson = resolveOptionalMember(group.getId(), req.chairpersonMemberId());
        Member treasurer = resolveOptionalMember(group.getId(), req.treasurerMemberId());

        MeetingSession meeting = MeetingSession.builder()
                .group(group)
                .scheduledAt(req.scheduledAt())
                .startedAt(Instant.now())
                .status(MeetingSession.MeetingStatus.IN_PROGRESS)
                .confirmedStart(true)
                .secretary(secretary)
                .chairperson(chairperson)
                .treasurer(treasurer)
                .build();

        meeting = meetingRepo.save(meeting);
        auditService.log(actorId, "MEETING_STARTED", "MeetingSession", meeting.getId(), null, Map.of("groupId", group.getId()));

        Map<String, Object> result = new HashMap<>();
        result.put("meetingId", meeting.getId());
        result.put("status", meeting.getStatus().name());
        result.put("popupMessage", "Meeting started successfully.");
        result.put("groupMembers", buildMeetingMembers(meeting));
        return result;
    }

    public Map<String, Object> getMeetingMembers(UUID meetingId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);

        Map<String, Object> result = new HashMap<>();
        result.put("meetingId", meeting.getId());
        result.put("groupId", meeting.getGroup().getId());
        result.put("status", meeting.getStatus().name());
        result.put("members", buildMeetingMembers(meeting));
        return result;
    }

    @Transactional
    public Map<String, Object> markAttendance(UUID meetingId, MeetingAttendanceRequest req, String actorId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);
        ensureMeetingOpen(meeting);

        Member member = resolveMemberForGroup(meeting.getGroup().getId(), req.memberId());
        MeetingAttendance.AttendanceStatus status = parseAttendanceStatus(req.status());

        MeetingAttendance attendance = attendanceRepo.findByMeeting_IdAndMember_Id(meetingId, member.getId())
                .orElseGet(() -> MeetingAttendance.builder().meeting(meeting).member(member).build());
        attendance.setStatus(status);
        attendance = attendanceRepo.save(attendance);

        auditService.log(actorId, "MEETING_ATTENDANCE_MARKED", "MeetingAttendance", attendance.getId(), null,
                Map.of("meetingId", meetingId, "memberId", member.getId(), "status", status.name()));

        return Map.of(
                "meetingId", meetingId,
                "memberId", member.getId(),
                "memberName", member.getFullName(),
                "status", attendance.getStatus().name(),
                "markedAt", attendance.getMarkedAt()
        );
    }

    public Map<String, Object> getAttendance(UUID meetingId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);
        List<MeetingAttendance> rows = attendanceRepo.findByMeeting_Id(meetingId);

        long present = rows.stream().filter(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.PRESENT).count();
        long late = rows.stream().filter(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.LATE).count();
        long absent = rows.stream().filter(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.ABSENT).count();

        Map<String, Object> result = new HashMap<>();
        result.put("meetingId", meeting.getId());
        result.put("status", meeting.getStatus().name());
        result.put("summary", Map.of("present", present, "late", late, "absent", absent));
        result.put("attendance", rows.stream()
                .sorted(Comparator.comparing(a -> a.getMember().getFullName(), String.CASE_INSENSITIVE_ORDER))
                .map(a -> Map.of(
                        "memberId", a.getMember().getId(),
                        "memberName", a.getMember().getFullName(),
                        "status", a.getStatus().name(),
                        "markedAt", a.getMarkedAt()))
                .toList());
        return result;
    }

    @Transactional
    public Map<String, Object> recordContribution(UUID meetingId, MeetingContributionRequest req, String actorId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);
        ensureMeetingOpen(meeting);

        Member member = resolveMemberForGroup(meeting.getGroup().getId(), req.memberId());

        Transaction tx = Transaction.builder()
                .member(member)
                .group(meeting.getGroup())
                .amount(req.amount())
                .type(Transaction.TransactionType.SAVING)
                .syncStatus(Transaction.SyncStatus.PENDING)
                .transactionTimestamp(Instant.now())
                .originDevice(meetingMarker(meetingId))
                .build();
        tx = txRepo.save(tx);

        BigDecimal currentMemberSavings = member.getTotalSavings() != null ? member.getTotalSavings() : BigDecimal.ZERO;
        member.setTotalSavings(currentMemberSavings.add(req.amount()));
        memberRepo.save(member);

        BigDecimal currentCapital = meeting.getGroup().getTotalCapital() != null ? meeting.getGroup().getTotalCapital() : BigDecimal.ZERO;
        meeting.getGroup().setTotalCapital(currentCapital.add(req.amount()));
        groupRepo.save(meeting.getGroup());

        auditService.log(actorId, "MEETING_CONTRIBUTION_RECORDED", "Transaction", tx.getId(), null,
                Map.of("meetingId", meetingId, "memberId", member.getId(), "amount", req.amount()));

        return Map.of(
                "meetingId", meetingId,
                "transactionId", tx.getId(),
                "memberId", member.getId(),
                "memberName", member.getFullName(),
                "amount", tx.getAmount(),
                "transactionType", tx.getType().name(),
                "totalCollected", getSavingsTotalValue(meeting)
        );
    }

    public Map<String, Object> getTotalSavings(UUID meetingId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);

        return Map.of(
                "meetingId", meetingId,
                "status", meeting.getStatus().name(),
                "totalSavingsCollected", getSavingsTotalValue(meeting)
        );
    }

    @Transactional
    public Map<String, Object> processLoan(UUID meetingId, MeetingLoanProcessRequest req, String actorId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);
        ensureMeetingOpen(meeting);

        Member member = resolveMemberForGroup(meeting.getGroup().getId(), req.memberId());
        int riskScore = calculateLoanRisk(member, req.principal());

        Loan loan = Loan.builder()
                .member(member)
                .principal(req.principal())
                .interestAccrued(BigDecimal.ZERO)
                .amountRepaid(BigDecimal.ZERO)
                .dueDate(req.dueDate())
                .status(Loan.LoanStatus.ACTIVE)
                .riskScore(riskScore)
                .riskJustification(meetingMarker(meetingId) + " | Loan processed during meeting workflow")
                .build();
        loan = loanRepo.save(loan);

        auditService.log(actorId, "MEETING_LOAN_PROCESSED", "Loan", loan.getId(), null,
                Map.of("meetingId", meetingId, "memberId", member.getId(), "principal", req.principal(), "riskScore", riskScore));

        return Map.of(
                "meetingId", meetingId,
                "loanId", loan.getId(),
                "memberId", member.getId(),
                "memberName", member.getFullName(),
                "principal", loan.getPrincipal(),
                "riskScore", loan.getRiskScore(),
                "riskLevel", toRiskLevel(loan.getRiskScore()),
                "status", loan.getStatus().name()
        );
    }

    public Map<String, Object> getLoanRiskForMeeting(UUID meetingId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);
        Instant end = meeting.getClosedAt() != null ? meeting.getClosedAt() : Instant.now();
        String marker = meetingMarker(meetingId);

        List<Map<String, Object>> rows = loanRepo.findByGroupId(meeting.getGroup().getId()).stream()
                .filter(l -> l.getCreatedAt() != null)
                .filter(l -> !l.getCreatedAt().isBefore(meeting.getStartedAt()) && !l.getCreatedAt().isAfter(end))
                .filter(l -> l.getRiskJustification() != null && l.getRiskJustification().contains(marker))
                .sorted(Comparator.comparing(Loan::getRiskScore, Comparator.nullsLast(Integer::compareTo)).reversed())
                .map(l -> {
                    Map<String, Object> row = new HashMap<>();
                    row.put("loanId", l.getId());
                    row.put("memberId", l.getMember().getId());
                    row.put("memberName", l.getMember().getFullName());
                    row.put("principal", l.getPrincipal());
                    row.put("riskScore", l.getRiskScore());
                    row.put("riskLevel", toRiskLevel(l.getRiskScore()));
                    row.put("riskJustification", l.getRiskJustification());
                    row.put("status", l.getStatus().name());
                    return row;
                })
                .toList();

        return Map.of(
                "meetingId", meetingId,
                "status", meeting.getStatus().name(),
                "loanRiskAccordion", rows
        );
    }

    @Transactional
    public Map<String, Object> closeMeeting(UUID meetingId, CloseMeetingRequest req, String actorId) {
        MeetingSession meeting = getMeetingOrThrow(meetingId);
        ensureMeetingOpen(meeting);

        if (Boolean.FALSE.equals(req.confirmClose())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Meeting close requires confirmation.");
        }

        meeting.setStatus(MeetingSession.MeetingStatus.CLOSED);
        meeting.setClosedAt(Instant.now());
        meeting.setCloseNote(req.closeNote());
        meetingRepo.save(meeting);

        auditService.log(actorId, "MEETING_CLOSED", "MeetingSession", meeting.getId(), null,
                Map.of("closeNote", req.closeNote() != null ? req.closeNote() : ""));

        return Map.of(
                "meetingId", meeting.getId(),
                "status", meeting.getStatus().name(),
                "closedAt", meeting.getClosedAt(),
                "totalSavingsCollected", getSavingsTotalValue(meeting)
        );
    }

    private VSLAGroup getGroupOrThrow(UUID groupId) {
        return groupRepo.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Group not found: " + groupId));
    }

    private MeetingSession getMeetingOrThrow(UUID meetingId) {
        return meetingRepo.findById(meetingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Meeting not found: " + meetingId));
    }

    private void ensureMeetingOpen(MeetingSession meeting) {
        if (meeting.getStatus() != MeetingSession.MeetingStatus.IN_PROGRESS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Meeting is already closed.");
        }
    }

    private Member resolveOptionalMember(UUID groupId, UUID memberId) {
        if (memberId == null) {
            return null;
        }
        return resolveMemberForGroup(groupId, memberId);
    }

    private Member resolveMemberForGroup(UUID groupId, UUID memberId) {
        Member member = memberRepo.findById(memberId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Member not found: " + memberId));
        if (!member.getGroup().getId().equals(groupId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Member does not belong to the selected group: " + memberId);
        }
        return member;
    }

    private List<Map<String, Object>> buildMeetingMembers(MeetingSession meeting) {
        List<Member> members = memberRepo.findByGroup_Id(meeting.getGroup().getId());
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Member member : members) {
            String role = "MEMBER";
            if (meeting.getSecretary() != null && meeting.getSecretary().getId().equals(member.getId())) {
                role = "SECRETARY";
            } else if (meeting.getChairperson() != null && meeting.getChairperson().getId().equals(member.getId())) {
                role = "CHAIRPERSON";
            } else if (meeting.getTreasurer() != null && meeting.getTreasurer().getId().equals(member.getId())) {
                role = "TREASURER";
            }

            Map<String, Object> row = toMemberRow(member);
            row.put("meetingRole", role);
            rows.add(row);
        }
        rows.sort(Comparator.comparing(m -> String.valueOf(m.get("fullName")), String.CASE_INSENSITIVE_ORDER));
        return rows;
    }

    private Map<String, Object> toMemberRow(Member member) {
        Map<String, Object> row = new HashMap<>();
        row.put("memberId", member.getId());
        row.put("fullName", member.getFullName());
        row.put("phoneNumber", member.getPhoneNumber());
        row.put("status", member.getStatus().name());
        row.put("totalSavings", member.getTotalSavings());
        row.put("consistencyScore", member.getConsistencyScore());
        return row;
    }

    private MeetingAttendance.AttendanceStatus parseAttendanceStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attendance status is required.");
        }
        try {
            return MeetingAttendance.AttendanceStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid attendance status. Use PRESENT, LATE, or ABSENT.");
        }
    }

    private int calculateLoanRisk(Member member, BigDecimal principal) {
        int consistency = member.getConsistencyScore() != null ? member.getConsistencyScore() : 50;
        int baseRisk = 100 - consistency;

        long activeLoanCount = loanRepo.findByMember_Id(member.getId()).stream()
                .filter(l -> l.getStatus() == Loan.LoanStatus.ACTIVE
                        || l.getStatus() == Loan.LoanStatus.OVERDUE
                        || l.getStatus() == Loan.LoanStatus.DEFAULTED)
                .count();

        int activeLoanWeight = (int) Math.min(30, activeLoanCount * 10);
        int amountWeight = principal.compareTo(member.getTotalSavings() != null ? member.getTotalSavings() : BigDecimal.ZERO) > 0 ? 15 : 5;

        int score = baseRisk + activeLoanWeight + amountWeight;
        return Math.max(0, Math.min(100, score));
    }

    private String toRiskLevel(Integer score) {
        if (score == null) {
            return "UNKNOWN";
        }
        if (score >= 80) {
            return "CRITICAL";
        }
        if (score >= 60) {
            return "HIGH";
        }
        if (score >= 40) {
            return "MEDIUM";
        }
        return "LOW";
    }

    private BigDecimal getSavingsTotalValue(MeetingSession meeting) {
        Instant from = meeting.getStartedAt();
        Instant to = meeting.getClosedAt() != null ? meeting.getClosedAt() : Instant.now();
        String marker = meetingMarker(meeting.getId());

        return txRepo.findByGroupAndDateRange(meeting.getGroup().getId(), from, to).stream()
                .filter(tx -> tx.getType() == Transaction.TransactionType.SAVING)
                .filter(tx -> marker.equals(tx.getOriginDevice()))
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private String meetingMarker(UUID meetingId) {
        return MEETING_MARKER_PREFIX + meetingId;
    }
}

