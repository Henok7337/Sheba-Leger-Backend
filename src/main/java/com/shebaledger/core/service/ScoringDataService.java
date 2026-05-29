package com.shebaledger.core.service;

import com.shebaledger.core.entity.Member;
import com.shebaledger.core.repository.LoanRepository;
import com.shebaledger.core.repository.MeetingAttendanceRepository;
import com.shebaledger.core.repository.MeetingContributionRepository;
import com.shebaledger.core.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Provides normalized scoring factors (0.0–1.0) for the Identity Server's
 * credit scoring engine. All three factors feed into the weighted formula:
 *   score = (savings × 0.40 + repayment × 0.40 + attendance × 0.20) × 100
 *
 * Returns 0.5 (neutral) instead of 0.0 when a member has no history yet,
 * preventing new members from being unfairly penalised.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ScoringDataService {

    private static final BigDecimal NEUTRAL = BigDecimal.valueOf(0.5);
    private static final BigDecimal ONE     = BigDecimal.ONE;
    private static final BigDecimal ZERO    = BigDecimal.ZERO;

    private final MemberRepository              memberRepository;
    private final MeetingContributionRepository contributionRepository;
    private final MeetingAttendanceRepository   attendanceRepository;
    private final LoanRepository                loanRepository;

    // ── Single-member endpoints ────────────────────────────────────────────

    /**
     * Savings factor — two-component metric:
     *
     *   savings_factor = participation_rate × 0.70 + percentile_rank × 0.30
     *
     * participation_rate: fraction of closed group meetings where the member
     *   contributed anything at all. Measures consistency of showing up and saving.
     *
     * percentile_rank: fraction of group members whose average shares-per-meeting
     *   is strictly lower than this member's. Measures relative savings volume
     *   without an arbitrary ceiling — someone buying 5 shares/meeting when the
     *   group average is 1 will score higher than someone buying exactly 1.
     *
     * Both components naturally produce [0.0, 1.0] without relying on share_value
     * as a normalization denominator (share_value is a unit price, not a per-meeting
     * obligation).
     *
     * Returns 0.5 (neutral) when no meetings have occurred yet so new members
     * are not penalised.
     */
    @Transactional(readOnly = true)
    public BigDecimal getSavingsFactor(String identityUserId) {
        Optional<Member> memberOpt = memberRepository.findByIdentityUserId(identityUserId);
        if (memberOpt.isEmpty()) {
            log.warn("getSavingsFactor: no member found for identityUserId={}", identityUserId);
            return NEUTRAL;
        }
        Member member = memberOpt.get();
        UUID groupId  = member.getGroup().getId();
        UUID memberId = member.getId();

        long closedMeetings = attendanceRepository.countClosedMeetingsByGroup(groupId);
        if (closedMeetings == 0) {
            return NEUTRAL;
        }

        // ── Component 1: participation rate ───────────────────────────────────
        long meetingsContributed = contributionRepository.countClosedMeetingsWithContribution(memberId);
        BigDecimal participationRate = BigDecimal.valueOf(meetingsContributed)
                .divide(BigDecimal.valueOf(closedMeetings), 4, RoundingMode.HALF_UP);

        // ── Component 2: percentile rank by average shares ────────────────────
        BigDecimal memberAvgShares = contributionRepository.avgSharesByMember(memberId);
        if (memberAvgShares == null || memberAvgShares.compareTo(ZERO) == 0) {
            // Member has never contributed — 0th percentile, only participation counts
            return clamp(participationRate.multiply(BigDecimal.valueOf(0.70)));
        }

        long totalMembers = memberRepository.countByGroup_Id(groupId);
        BigDecimal percentileRank;
        if (totalMembers <= 0) {
            percentileRank = NEUTRAL;
        } else {
            long belowCount = contributionRepository
                    .countGroupMembersWithLowerAvgShares(groupId, memberAvgShares);
            percentileRank = BigDecimal.valueOf(belowCount)
                    .divide(BigDecimal.valueOf(totalMembers), 4, RoundingMode.HALF_UP);
        }

        return clamp(
            participationRate.multiply(BigDecimal.valueOf(0.70))
                .add(percentileRank.multiply(BigDecimal.valueOf(0.30)))
        );
    }

    /**
     * Repayment rate = paid loans / (paid + overdue + defaulted loans).
     * Returns 0.5 if the member has no closed loan history yet.
     */
    @Transactional(readOnly = true)
    public BigDecimal getRepaymentRate(String identityUserId) {
        Optional<Member> memberOpt = memberRepository.findByIdentityUserId(identityUserId);
        if (memberOpt.isEmpty()) {
            log.warn("getRepaymentRate: no member found for identityUserId={}", identityUserId);
            return NEUTRAL;
        }
        Member member = memberOpt.get();

        long closed = loanRepository.countClosedByMember(member.getId());
        if (closed == 0) {
            return NEUTRAL;
        }
        long paid = loanRepository.countPaidByMember(member.getId());
        return clamp(BigDecimal.valueOf(paid).divide(BigDecimal.valueOf(closed), 4, RoundingMode.HALF_UP));
    }

    /**
     * Attendance rate = attended (PRESENT or LATE) / closed meetings for group.
     * Returns 0.5 if no meetings have taken place yet.
     */
    @Transactional(readOnly = true)
    public Double getAttendanceRate(String identityUserId) {
        Optional<Member> memberOpt = memberRepository.findByIdentityUserId(identityUserId);
        if (memberOpt.isEmpty()) {
            log.warn("getAttendanceRate: no member found for identityUserId={}", identityUserId);
            return 0.5;
        }
        Member member = memberOpt.get();

        long total = attendanceRepository.countClosedMeetingsByGroup(member.getGroup().getId());
        if (total == 0) {
            return 0.5;
        }
        long attended = attendanceRepository.countAttendedByMember(member.getId());
        double rate = (double) attended / total;
        return Math.min(1.0, Math.max(0.0, rate));
    }

    // ── Batch endpoint ─────────────────────────────────────────────────────

    public record ScoringFactors(BigDecimal savingsFactor, BigDecimal repaymentRate, Double attendanceRate) {}

    /**
     * Batch version: returns all three factors for a list of identityUserIds.
     * Used by the Identity Server's nightly scheduler to avoid N×3 HTTP calls.
     */
    @Transactional(readOnly = true)
    public Map<String, ScoringFactors> getBatchScoringFactors(List<String> identityUserIds) {
        Map<String, ScoringFactors> result = new HashMap<>();
        for (String uid : identityUserIds) {
            try {
                result.put(uid, new ScoringFactors(
                        getSavingsFactor(uid),
                        getRepaymentRate(uid),
                        getAttendanceRate(uid)
                ));
            } catch (Exception e) {
                log.warn("getBatchScoringFactors: failed for identityUserId={}: {}", uid, e.getMessage());
                result.put(uid, new ScoringFactors(NEUTRAL, NEUTRAL, 0.5));
            }
        }
        return result;
    }

    // ── Consistency score sync ─────────────────────────────────────────────

    /**
     * Called by the Identity Server after each score calculation to keep the
     * Core Server's local fallback value in sync.
     */
    @Transactional
    public void updateConsistencyScore(String identityUserId, int score) {
        memberRepository.findByIdentityUserId(identityUserId).ifPresentOrElse(
                member -> {
                    member.setConsistencyScore(score);
                    memberRepository.save(member);
                    log.debug("Updated consistencyScore={} for identityUserId={}", score, identityUserId);
                },
                () -> log.warn("updateConsistencyScore: no member found for identityUserId={}", identityUserId)
        );
    }

    // ── Helper ─────────────────────────────────────────────────────────────

    private BigDecimal clamp(BigDecimal value) {
        if (value == null) return NEUTRAL;
        return value.max(ZERO).min(ONE);
    }
}
