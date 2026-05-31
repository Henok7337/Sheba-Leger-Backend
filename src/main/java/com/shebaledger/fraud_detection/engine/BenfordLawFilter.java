package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Applies Benford's Law to detect anomalous digit distributions in transaction amounts.
 * Requires a minimum of 100 samples for statistically meaningful results.
 * Designed for batch/nightly analysis — not per-transaction evaluation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BenfordLawFilter implements RuleFilter {

    private static final int MIN_SAMPLE_SIZE = 100;
    private static final double[] BENFORD_IDEAL = {0.301, 0.176, 0.125, 0.097, 0.079, 0.067, 0.058, 0.051, 0.046};

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.BENFORD;
    }

    @Override
    public FraudAssessment calculateRisk(Map<String, Object> transactionData) {
        @SuppressWarnings("unchecked")
        List<Double> amounts = (List<Double>) transactionData.get("batchAmounts");

        if (amounts == null || amounts.size() < MIN_SAMPLE_SIZE) {
            log.debug("Benford analysis skipped — insufficient sample size ({}/{})",
                amounts == null ? 0 : amounts.size(), MIN_SAMPLE_SIZE);
            return FraudAssessment.builder()
                    .riskScore(0.0)
                    .reason("Insufficient sample size for Benford analysis.")
                    .filterName(getFilterName())
                    .build();
        }

        Map<Integer, Long> counts = amounts.stream()
                .map(this::getFirstDigit)
                .filter(d -> d > 0)
                .collect(Collectors.groupingBy(d -> d, Collectors.counting()));

        double totalMad = 0.0;
        for (int i = 1; i <= 9; i++) {
            double observed = (double) counts.getOrDefault(i, 0L) / amounts.size();
            totalMad += Math.abs(observed - BENFORD_IDEAL[i - 1]);
        }

        double averageMad = totalMad / 9.0;
        double threshold = (Double) transactionData.getOrDefault("threshold", 0.1);

        if (averageMad > threshold) {
            String reason = String.format(
                "Benford's Law anomaly: digit distribution deviates from statistical norms (MAD=%.4f, limit=%.4f).",
                averageMad, threshold);
            double riskScore = Math.min(1.0, averageMad / threshold);
            return FraudAssessment.builder()
                    .riskScore(riskScore)
                    .reason(reason)
                    .filterName(getFilterName())
                    .build();
        }

        return FraudAssessment.builder()
                .riskScore(0.0)
                .reason("Transaction amount distribution matches expected statistical norms.")
                .filterName(getFilterName())
                .build();
    }

    @Override
    public FraudAssessment evaluateDataset(List<Transaction> transactions, FraudRule rule) {
        List<Double> amounts = transactions.stream()
                .map(Transaction::getAmount)
                .filter(Objects::nonNull)
                .map(BigDecimal::doubleValue)
                .toList();

        Map<String, Object> payload = Map.of(
            "batchAmounts", amounts,
            "threshold", rule.getThresholdValue().doubleValue()
        );
        return calculateRisk(payload);
    }

    private int getFirstDigit(Double amount) {
        if (amount == null || amount == 0) return 0;
        String s = String.valueOf(Math.abs(amount)).replace(".", "").replaceFirst("^0*", "");
        return s.isEmpty() ? 0 : Character.getNumericValue(s.charAt(0));
    }
}
