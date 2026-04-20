package com.shebaledger.core.engine.fraud;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.MeetingAttendance;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.MeetingAttendanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * AttendanceGateFilter
 * INTEGRATED: Cross-references financial activity with official presence records.
 * RUTHLESS OPTIMIZATION: Operates on Core Entities, eliminating Feign/UUID parsing overhead.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttendanceGateFilter implements RuleFilter {

    private final MeetingAttendanceRepository attendanceRepository;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        // Preserving original categories
        return category == FraudRule.RuleCategory.INTEGRITY || category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public FraudAssessment evaluate(Transaction transaction, FraudRule rule) {
        // 1. Structural Validation (Preserving your "Fail-Closed" logic)
        if (transaction.getMember() == null || transaction.getMeetingId() == null) {
            return FraudAssessment.builder()
                    .riskScore(1.0)
                    .reason("STRUCTURAL_BYPASS: Transaction missing required member or meeting reference.")
                    .filterName("Attendance_Gate")
                    .build();
        }

        // 2. Secure Check: Querying local MeetingAttendanceRepository directly
        boolean wasActuallyPresent = attendanceRepository.existsByMember_IdAndMeeting_IdAndStatus(
                transaction.getMember().getId(),
                transaction.getMeetingId(),
                MeetingAttendance.AttendanceStatus.PRESENT
        );

        if (!wasActuallyPresent) {
            log.error("Attendance Spoofing Detected: User {} attempted transaction for Meeting {}", 
                    transaction.getMember().getId(), transaction.getMeetingId());

            return FraudAssessment.builder()
                    .riskScore(1.0)
                    .reason(String.format("SECURITY BREACH: Member attempted sync for Meeting %s but was officially marked ABSENT.", 
                            transaction.getMeetingId()))
                    .filterName("Attendance_Gate")
                    .build();
        }

        return new FraudAssessment(0.0, "Attendance verified.");
    }
}
