package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.client.MeetingServiceClient;
import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.model.FraudAssessment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Verifies that a member was officially present at the meeting associated with a
 * SAVING or DEPOSIT transaction. Returns zero risk for transaction types that
 * legitimately occur outside of meetings (REPAYMENT, WITHDRAWAL, FINE, SHARE_OUT).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttendanceGateFilter implements RuleFilter {

    private static final Set<String> NON_MEETING_TYPES =
            Set.of("REPAYMENT", "WITHDRAWAL", "FINE", "SHARE_OUT");

    private final MeetingServiceClient meetingServiceClient;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.INTEGRITY;
    }

    @Override
    public FraudAssessment calculateRisk(Map<String, Object> transactionData) {
        try {
            String txType = transactionData.get("transactionType") != null
                    ? transactionData.get("transactionType").toString() : "";

            // Only gate transaction types that are expected to occur at meetings
            if (NON_MEETING_TYPES.contains(txType)) {
                return FraudAssessment.builder()
                        .riskScore(0.0)
                        .reason("Non-meeting transaction type (" + txType + "); attendance gate not applicable.")
                        .filterName(getFilterName())
                        .build();
            }

            if (transactionData.get("memberId") == null || transactionData.get("tenantId") == null) {
                log.error("AttendanceGate: missing memberId or tenantId in payload.");
                return FraudAssessment.builder()
                        .riskScore(1.0)
                        .reason("STRUCTURAL_BYPASS: sync payload missing required identity fields.")
                        .filterName(getFilterName())
                        .build();
            }

            UUID memberId  = UUID.fromString(transactionData.get("memberId").toString());
            UUID groupId   = UUID.fromString(transactionData.get("tenantId").toString());

            // Path A: transaction carries an explicit meetingId (admin-UI created transactions)
            Object meetingIdObj = transactionData.get("meetingId");
            if (meetingIdObj != null && !meetingIdObj.toString().isBlank()) {
                UUID meetingId = UUID.fromString(meetingIdObj.toString());
                boolean wasPresent = meetingServiceClient.isMemberPresent(memberId, meetingId);
                if (!wasPresent) {
                    String reason = String.format(
                        "ATTENDANCE_SPOOF: Member %s submitted a %s for meeting %s but was marked ABSENT.",
                        memberId, txType, meetingId);
                    log.error(reason);
                    return FraudAssessment.builder()
                            .riskScore(1.0).reason(reason).filterName(getFilterName()).build();
                }
                return FraudAssessment.builder()
                        .riskScore(0.0)
                        .reason("Attendance verified — member was present at the meeting.")
                        .filterName(getFilterName()).build();
            }

            // Path B: offline-synced transaction — infer the meeting from group + transaction timestamp
            Object tsObj = transactionData.get("transactionTimestamp");
            if (tsObj == null) {
                return FraudAssessment.builder()
                        .riskScore(0.0)
                        .reason("No timestamp available; attendance gate skipped.")
                        .filterName(getFilterName()).build();
            }
            Instant timestamp = tsObj instanceof Instant i ? i : Instant.parse(tsObj.toString());
            Optional<Boolean> presence = meetingServiceClient.verifyPresenceAtTime(memberId, groupId, timestamp);

            if (presence.isEmpty()) {
                // No active meeting found at the transaction time — cannot verify, allow through
                return FraudAssessment.builder()
                        .riskScore(0.0)
                        .reason("No meeting was active at transaction time; attendance gate skipped.")
                        .filterName(getFilterName()).build();
            }
            if (!presence.get()) {
                String reason = String.format(
                    "ATTENDANCE_SPOOF: Member %s submitted a %s but was marked ABSENT at the inferred meeting.",
                    memberId, txType);
                log.error(reason);
                return FraudAssessment.builder()
                        .riskScore(1.0).reason(reason).filterName(getFilterName()).build();
            }
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("Attendance verified via meeting inference — member was present.")
                    .filterName(getFilterName()).build();

        } catch (IllegalArgumentException e) {
            log.error("AttendanceGate UUID parsing error: {}", e.getMessage());
            return FraudAssessment.builder()
                    .riskScore(1.0)
                    .reason("MALFORMED_DATA: identity fields are not valid UUIDs.")
                    .filterName(getFilterName())
                    .build();
        } catch (Exception e) {
            log.warn("AttendanceGate external service failure: {}", e.getMessage());
            // Fail-open on transient service errors to avoid blocking legitimate transactions
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("VERIFICATION_FAILURE: external service unavailable; failing open.")
                    .filterName(getFilterName())
                    .build();
        }
    }
}
