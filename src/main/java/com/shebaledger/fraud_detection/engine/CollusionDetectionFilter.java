package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Detects device-sharing collusion: multiple distinct VSLA members syncing
 * from the same device fingerprint within a 30-day window.
 *
 * <p>In legitimate use each device belongs to one member. When several members
 * share a device it typically indicates account-sharing, coordinated fabrication
 * of contributions, or a compromised secretary device used to submit on behalf
 * of absent members.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CollusionDetectionFilter implements RuleFilter {

    private static final int LOOKBACK_DAYS = 30;

    private final TransactionRepository transactionRepository;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.COLLUSION;
    }

    @Override
    public FraudAssessment calculateRisk(Map<String, Object> transactionData) {
        Object deviceObj = transactionData.get("originDevice");
        if (deviceObj == null || deviceObj.toString().isBlank()) {
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("No device fingerprint present; collusion check skipped.")
                    .filterName(getFilterName())
                    .build();
        }

        String device = deviceObj.toString();
        int maxSharedDevices = ((Number) transactionData.getOrDefault("threshold", 2.0)).intValue();
        Instant since = Instant.now().minus(LOOKBACK_DAYS, ChronoUnit.DAYS);

        long distinctMembers;
        try {
            distinctMembers = transactionRepository.countDistinctMembersByDevice(device, since);
        } catch (Exception e) {
            log.error("CollusionDetectionFilter: repository query failed for device {}: {}", device, e.getMessage());
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("Collusion check skipped due to query failure.")
                    .filterName(getFilterName())
                    .build();
        }

        if (distinctMembers > maxSharedDevices) {
            double excess = (double) (distinctMembers - maxSharedDevices) / maxSharedDevices;
            double riskScore = Math.min(1.0, 0.6 + excess * 0.4);
            String reason = String.format(
                "COLLUSION_DEVICE: device '%s' used by %d distinct members in the last %d days (limit: %d).",
                device, distinctMembers, LOOKBACK_DAYS, maxSharedDevices);
            log.warn(reason);
            return FraudAssessment.builder()
                    .riskScore(riskScore)
                    .reason(reason)
                    .filterName(getFilterName())
                    .build();
        }

        return FraudAssessment.builder()
                .riskScore(0.0)
                .reason(String.format("Device used by %d member(s) — within acceptable limit of %d.",
                    distinctMembers, maxSharedDevices))
                .filterName(getFilterName())
                .build();
    }
}
