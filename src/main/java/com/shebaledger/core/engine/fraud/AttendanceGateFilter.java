package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.client.MeetingServiceClient;
import com.shebaledger.fraud_detection.entity.FraudRule;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * AttendanceGateFilter
 * FIXED: Null-Pointer Safety and Structural Validation.
 * Eliminates Payload Trust for Attendance and ensures structural integrity.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttendanceGateFilter implements RuleFilter {

    private final MeetingServiceClient meetingServiceClient;
    private String lastReason;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.INTEGRITY || category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public double calculateRisk(Map<String, Object> transactionData, FraudRule rule) {
        try {
            // FIX #4: Null-safety check for required identification fields
            if (transactionData.get("memberId") == null || transactionData.get("tenantId") == null) {
                this.lastReason = "STRUCTURAL_BYPASS: Sync payload missing required memberId or tenantId.";
                log.error("AttendanceGate Critical Failure: Missing identity headers.");
                return 1.0; // Fail-closed
            }

            UUID memberId = UUID.fromString(transactionData.get("memberId").toString());
            
            // FIX #4: Check for meetingId before calling .toString()
            Object meetingIdObj = transactionData.get("meetingId");
            if (meetingIdObj == null) {
                this.lastReason = "ATTENDANCE_BYPASS: No Meeting ID provided for verification.";
                return 1.0; 
            }

            UUID meetingId = UUID.fromString(meetingIdObj.toString());

            // SECURE CHECK: Call Meeting Service to verify actual presence
            boolean wasActuallyPresent = meetingServiceClient.isMemberPresent(memberId, meetingId);

            if (!wasActuallyPresent) {
                this.lastReason = String.format(
                    "SECURITY BREACH: Member %s attempted sync for Meeting %s but was officially marked ABSENT.", 
                    memberId, meetingId
                );
                log.error("Attendance Spoofing Detected: User {}", memberId);
                return 1.0;
            }

            return 0.0;
            
        } catch (IllegalArgumentException e) {
            log.error("UUID Parsing Error in AttendanceGate: {}", e.getMessage());
            this.lastReason = "MALFORMED_DATA: Identification strings are not valid UUIDs.";
            return 1.0;
        } catch (Exception e) {
            log.error("AttendanceGate System Error: {}", e.getMessage());
            this.lastReason = "VERIFICATION_FAILURE: External service error or record missing.";
            return 0.8; // High risk for system uncertainty
        }
    }

    @Override
    public String getReason() {
        return lastReason;
    }
}
