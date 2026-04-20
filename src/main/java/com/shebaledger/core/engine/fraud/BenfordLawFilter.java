package com.shebaledger.core.engine.fraud;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BenfordLawFilter
 * INTEGRATED: Detects fabricated data by analyzing leading digit distribution.
 * OPTIMIZED: Evaluates entire datasets in memory without recursive DB calls.
 */
@Slf4j
@Component
public class BenfordLawFilter implements RuleFilter {

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.BENFORD;
    }

    @Override
    public FraudAssessment evaluate(Transaction transaction, FraudRule rule) {
        // Benford's law cannot be evaluated on a single transaction.
        // It is bypassed during real-time sync and handled by the Dataset evaluator below.
        return new FraudAssessment(0.0, "Bypassed for real-time analysis");
    }

    /**
     * NEW: Evaluates a bulk dataset of transactions for statistical anomalies.
     * This is the ONLY method that should be called by BenfordAnalysisService.
     * 
     * Benford's Law is a statistical test on an entire dataset, not individual transactions.
     * A single 500 ETB withdrawal cannot violate Benford's Law.
     * But 250 transactions whose leading digits are artificially uniform violate it.
     */
    public FraudAssessment evaluateDataset(List<Transaction> history, FraudRule rule) {
        if (history == null || history.size() < 100) {
            return new FraudAssessment(0.0, "Sample size too small for statistical significance");
        }

        List<Double> amounts = history.stream()
                .map(tx -> tx.getAmount().doubleValue())
                .collect(Collectors.toList());

        Map<Integer, Long> counts = amounts.stream()
                .map(this::getFirstDigit)
                .filter(digit -> digit > 0)
                .collect(Collectors.groupingBy(digit -> digit, Collectors.counting()));

        double totalMad = 0.0;
        double[] ideal = {0.301, 0.176, 0.125, 0.097, 0.079, 0.067, 0.058, 0.051, 0.046};

        for (int i = 1; i <= 9; i++) {
            double observed = (double) counts.getOrDefault(i, 0L) / amounts.size();
            totalMad += Math.abs(observed - ideal[i - 1]);
        }

        double averageMad = totalMad / 9;
        double threshold = rule.getThresholdValue().doubleValue();

        if (averageMad > threshold) {
            double calculatedScore = Math.min(1.0, (averageMad / threshold) * 0.5);
            return FraudAssessment.builder()
                    .riskScore(calculatedScore)
                    .reason(String.format(
                        "Benford's Law Anomaly: Group data distribution deviates from statistical norms (MAD: %.4f, Limit: %.4f). Possible ledger fabrication.",
                        averageMad, threshold))
                    .filterName("Benford_Law_Filter")
                    .build();
        }

        return new FraudAssessment(0.0, "Statistical distribution within normal range");
    }

    private int getFirstDigit(Double amount) {
        if (amount == null || amount == 0) return 0;
        String s = String.valueOf(Math.abs(amount)).replace(".", "").replaceFirst("^0*", "");
        return s.isEmpty() ? 0 : Character.getNumericValue(s.charAt(0));
    }
}
