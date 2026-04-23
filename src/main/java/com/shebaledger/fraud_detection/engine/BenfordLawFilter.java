package com.shebaledger.fraud_detection.engine;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class BenfordLawFilter implements RuleFilter {

    private String lastReason;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.BENFORD;
    }

    @Override
    public double calculateRisk(Map<String, Object> transactionData) {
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
        double threshold = (Double) transactionData.getOrDefault("threshold", 0.1);

        if (averageMad > threshold) {
            this.lastReason = String.format(
                "Benford's Law Anomaly: Data distribution deviates from statistical norms (MAD: %.4f, Limit: %.4f).",
                averageMad, threshold
            );
            return Math.min(1.0, (averageMad / threshold) * 0.5);
        }

        return 0.0;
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
        double risk = calculateRisk(payload);

        return FraudAssessment.builder()
                .riskScore(risk)
                .reason(lastReason)
                .filterName(getFilterName())
                .build();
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

