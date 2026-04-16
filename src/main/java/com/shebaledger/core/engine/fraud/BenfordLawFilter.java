package com.shebaledger.fraud_detection.engine;

import com.shebaledger.fraud_detection.entity.FraudRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BenfordLawFilter
 * Analyzes the logarithmic distribution of transaction amounts to detect 
 * fabricated data entries in offline sync batches.
 * Aligned with the "Heuristic Anomalies" section of the Risk Framework.
 */
@Component
@RequiredArgsConstructor
public class BenfordLawFilter implements RuleFilter {

    private String lastReason;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public double calculateRisk(Map<String, Object> transactionData, FraudRule rule) {
        // This filter typically processes a batch of transaction amounts
        @SuppressWarnings("unchecked")
        List<Double> amounts = (List<Double>) transactionData.get("batchAmounts");

        if (amounts == null || amounts.size() < 10) {
            return 0.0; // Statistical significance requires a minimum sample size
        }

        // Count occurrences of leading digits 1-9
        Map<Integer, Long> counts = amounts.stream()
                .map(this::getFirstDigit)
                .filter(digit -> digit > 0)
                .collect(Collectors.groupingBy(digit -> digit, Collectors.counting()));

        // Calculate Mean Absolute Deviation (MAD) from Benford's Ideal Distribution
        double totalMad = 0.0;
        double[] ideal = {0.301, 0.176, 0.125, 0.097, 0.079, 0.067, 0.058, 0.051, 0.046};

        for (int i = 1; i <= 9; i++) {
            double observed = (double) counts.getOrDefault(i, 0L) / amounts.size();
            totalMad += Math.abs(observed - ideal[i - 1]);
        }

        double averageMad = totalMad / 9;
        double threshold = rule.getThresholdValue().doubleValue();

        if (averageMad > threshold) {
            this.lastReason = String.format(
                "Benford's Law Anomaly: Data distribution deviates from statistical norms (MAD: %.4f, Limit: %.4f).",
                averageMad, threshold
            );
            return Math.min(1.0, (averageMad / threshold) * 0.5);
        }

        return 0.0;
    }

    private int getFirstDigit(Double amount) {
        if (amount == null || amount == 0) return 0;
        String s = String.valueOf(Math.abs(amount)).replace(".", "").replaceFirst("^0*", "");
        return s.isEmpty() ? 0 : Character.getNumericValue(s.charAt(0));
    }

    @Override
    public String getReason() {
        return lastReason;
    }
}
