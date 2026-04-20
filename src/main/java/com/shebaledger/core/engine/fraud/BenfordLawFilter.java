package com.shebaledger.core.engine.fraud;

import com.shebaledger.core.entity.FraudRule;
import com.shebaledger.core.entity.Transaction;
import com.shebaledger.core.model.FraudAssessment;
import com.shebaledger.core.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * BenfordLawFilter
 * INTEGRATED: Detects fabricated data by analyzing leading digit distribution.
 * RUTHLESS OPTIMIZATION: Queries the local ledger for sample data instead of trusting sync payloads.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BenfordLawFilter implements RuleFilter {

    private final TransactionRepository transactionRepository;

    @Override
    public boolean supports(FraudRule.RuleCategory category) {
        return category == FraudRule.RuleCategory.BEHAVIORAL;
    }

    @Override
    public FraudAssessment evaluate(Transaction transaction, FraudRule rule) {
        // 1. RUTHLESS: Fetch recent history from the source of truth (Core DB)
        // We need a statistically significant sample size; use the latest 250 transactions.
        List<Transaction> history = transactionRepository.findTop250ByGroup_IdOrderByCreatedAtDesc(
                transaction.getGroup().getId()
        );

        if (history.size() < 100) {
            return new FraudAssessment(0.0, "Sample size too small for statistical significance");
        }

        List<Double> amounts = history.stream()
                .map(tx -> tx.getAmount().doubleValue())
                .collect(Collectors.toList());

        // 2. Count occurrences of leading digits 1-9 using your original logic
        Map<Integer, Long> counts = amounts.stream()
                .map(this::getFirstDigit)
                .filter(digit -> digit > 0)
                .collect(Collectors.groupingBy(digit -> digit, Collectors.counting()));

        // 3. Preservation of your original MAD calculation
        double totalMad = 0.0;
        double[] ideal = {0.301, 0.176, 0.125, 0.097, 0.079, 0.067, 0.058, 0.051, 0.046};

        for (int i = 1; i <= 9; i++) {
            double observed = (double) counts.getOrDefault(i, 0L) / amounts.size();
            totalMad += Math.abs(observed - ideal[i - 1]);
        }

        double averageMad = totalMad / 9;
        double threshold = rule.getThresholdValue().doubleValue();

        if (averageMad > threshold) {
            // Preservation of your dynamic risk scoring logic
            double calculatedScore = Math.min(1.0, (averageMad / threshold) * 0.5);
            
            return FraudAssessment.builder()
                    .riskScore(calculatedScore)
                    .reason(String.format(
                        "Benford's Law Anomaly: Data distribution deviates from statistical norms (MAD: %.4f, Limit: %.4f).",
                        averageMad, threshold))
                    .filterName("Benford_Law_Filter")
                    .build();
        }

        return new FraudAssessment(0.0, "Statistical distribution within normal range");
    }

    private int getFirstDigit(Double amount) {
        if (amount == null || amount == 0) return 0;
        // Your original logic to handle decimals and leading zeros
        String s = String.valueOf(Math.abs(amount)).replace(".", "").replaceFirst("^0*", "");
        return s.isEmpty() ? 0 : Character.getNumericValue(s.charAt(0));
    }
}
