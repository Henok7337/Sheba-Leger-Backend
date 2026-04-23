package com.shebaledger.core.service;

import com.shebaledger.core.entity.FraudAlert;
import com.shebaledger.core.repository.FraudAlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * FraudFeedbackService
 * ACTIVE LEARNING: Collects and processes feedback on fraud alert accuracy.
 * Used to improve model performance over time.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudFeedbackService {

    private final FraudAlertRepository fraudAlertRepository;

    /**
     * Records feedback on a fraud alert's accuracy.
     */
    @Transactional
    public boolean recordFeedback(UUID alertId, String userId, boolean isConfirmedFraud, String note) {
        Optional<FraudAlert> alertOpt = fraudAlertRepository.findById(alertId);
        if (alertOpt.isEmpty()) {
            log.warn("Feedback attempt for non-existent alert: {}", alertId);
            return false;
        }

        FraudAlert alert = alertOpt.get();

        // Prevent double feedback
        if (alert.getConfirmedFraud() != null) {
            log.warn("Alert {} already has feedback recorded", alertId);
            return false;
        }

        alert.setConfirmedFraud(isConfirmedFraud);
        alert.setFeedbackProvidedBy(userId);
        alert.setFeedbackProvidedAt(Instant.now());
        alert.setFeedbackNote(note);

        fraudAlertRepository.save(alert);

        log.info("Feedback recorded for alert {}: confirmedFraud={}, by={}", alertId, isConfirmedFraud, userId);

        // TODO: Trigger model retraining with this feedback
        // This could queue a job to update XGBoost model or adjust rule thresholds

        return true;
    }

    /**
     * Gets alerts awaiting feedback for active learning.
     */
    public List<FraudAlert> getAlertsAwaitingFeedback() {
        return fraudAlertRepository.findByConfirmedFraudIsNullAndIsActiveTrue();
    }

    /**
     * Calculates feedback statistics for model improvement.
     */
    public FeedbackStats calculateFeedbackStats() {
        List<FraudAlert> allAlerts = fraudAlertRepository.findAll();

        long totalFeedback = allAlerts.stream()
            .mapToLong(a -> a.getConfirmedFraud() != null ? 1 : 0)
            .sum();

        long truePositives = allAlerts.stream()
            .mapToLong(a -> (a.getConfirmedFraud() != null && a.getConfirmedFraud()) ? 1 : 0)
            .sum();

        long falsePositives = allAlerts.stream()
            .mapToLong(a -> (a.getConfirmedFraud() != null && !a.getConfirmedFraud()) ? 1 : 0)
            .sum();

        long totalAlerts = allAlerts.size();

        return new FeedbackStats(totalAlerts, totalFeedback, truePositives, falsePositives);
    }

    /**
     * Data class for feedback statistics.
     */
    public static class FeedbackStats {
        public final long totalAlerts;
        public final long totalFeedback;
        public final long truePositives;
        public final long falsePositives;
        public final double feedbackRate;
        public final double precision;

        public FeedbackStats(long totalAlerts, long totalFeedback, long truePositives, long falsePositives) {
            this.totalAlerts = totalAlerts;
            this.totalFeedback = totalFeedback;
            this.truePositives = truePositives;
            this.falsePositives = falsePositives;
            this.feedbackRate = totalAlerts > 0 ? (double) totalFeedback / totalAlerts : 0.0;
            this.precision = (truePositives + falsePositives) > 0 ?
                (double) truePositives / (truePositives + falsePositives) : 0.0;
        }
    }
}