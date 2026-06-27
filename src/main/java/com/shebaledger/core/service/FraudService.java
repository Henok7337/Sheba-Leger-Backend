package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.SyncPayloadRequest;
import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.dto.response.FraudDashboardResponse;
import com.shebaledger.core.entity.*;
import com.shebaledger.core.repository.*;
  
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Async;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import com.shebaledger.core.service.CommunicationService;
import com.shebaledger.fraud_detection.engine.TransactionEvaluationEngine;
import com.shebaledger.fraud_detection.engine.FraudDataMapper;

/**
 * Real-time fraud detection and risk monitoring.
 *
 * <p>Rules evaluated on every incoming transaction:
 * <ol>
 *   <li><b>Velocity violation</b>   — member exceeds N transactions / hour</li>
 *   <li><b>Round-number anomaly</b> — amount is a suspiciously exact round number
 *       that deviates &gt; X% from the member's historical average</li>
 *   <li><b>Unusual withdrawal</b>   — single withdrawal &gt; 3× average contribution</li>
 *   <li><b>Duplicate transaction</b> — same txId already exists in the ledger</li>
 * </ol>
 * Alerts above {@code CRITICAL} severity auto-block the member account
 * (status = SUSPENDED) and notify NGO admins via SMS.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FraudService {
    private final FraudAlertRepository alertRepo;
    private final MemberRepository memberRepo;
    private final TransactionRepository txRepo;
    private final VSLAGroupRepository groupRepo;
    private final AuditService auditService;
private final CommunicationService communicationService;
    private final TransactionEvaluationEngine transactionEvaluationEngine;
    private final FraudDataMapper fraudDataMapper;
    @Value("${fraud.velocity-limit}")
    private int velocityLimit;
    @Value("${fraud.round-number-threshold}")
    private BigDecimal roundThreshold;
    @Value("${fraud.auto-block-score}")
    private int autoBlockScore;

    /* ------------------------------------------------------------------ */
    /*  Analyse a single incoming transaction (called during sync)          */
    /* ------------------------------------------------------------------ */
    @Transactional
    public void analyzeIncomingTransaction(SyncPayloadRequest.TransactionEntry entry, 
                                           Map<UUID, BigDecimal> savingsSums, 
                                           Map<UUID, Long> recentCounts) {
        if (entry.getMemberId() == null) return;
        UUID memberId = UUID.fromString(entry.getMemberId());
        
        // Run lightweight heuristic checks first
        checkVelocity(memberId, entry, recentCounts);
        checkRoundNumber(memberId, entry, savingsSums);
        checkDuplicate(entry);
        checkUnusualWithdrawal(memberId, entry, savingsSums);
        
        // NOTE: Advanced AI model analysis (XGBoost, Benford, etc.) runs separately.
        // During real-time sync, we skip the sophisticated FraudEngineService.runAdvancedAnalysis()
        // because it would trigger heavy database queries. Instead, comprehensive analysis
        // is deferred to ScheduledJobs (nightly Benford) and async background processors.
    }

    /**
     * Run full advanced fraud engine analysis (called from scheduler or background jobs).
     * This includes XGBoost, graph analysis, and other CPU-intensive models.
     */
    @Transactional
    public void runAdvancedAnalysis(Transaction transaction) {
        try {
            // Use FraudDataMapper for consistent payload building
            Map<String, Object> payload = fraudDataMapper.mapTransaction(transaction);

            // Pass the flat map and transaction entity to the new engine
            transactionEvaluationEngine.evaluate(payload, transaction);
            
        } catch (Exception ex) {
            log.error("Advanced fraud analysis failed for tx {}: {}", transaction.getId(), ex.getMessage());
        }
    }

    /**
     * Runs advanced fraud analysis on a pre-mapped transaction payload.
     * Safe to call from background context with automatic context propagation via @Async.
     */
    @Async
    public void runAdvancedAnalysisOnPayload(Map<String, Object> payload, Transaction transaction) {
        try {
            // Pass the flat map directly to the engine
            transactionEvaluationEngine.evaluate(payload, transaction);
        } catch (Exception ex) {
            log.error("Advanced fraud analysis failed for tx {}: {}", payload.get("txId"), ex.getMessage());
        }
    }

    /**
     * Maps a Transaction entity to a fraud detection payload.
     * Public utility method for extracting data before virtual thread execution.
     */
    public Map<String, Object> mapTransactionToPayload(Transaction transaction) {
        return fraudDataMapper.mapTransaction(transaction);
    }
    @Transactional(readOnly = true)
    public FraudDashboardResponse getDashboard() {
        long totalActive = alertRepo.countActiveAlertsSince(Instant.EPOCH);
        long last24hAlerts = alertRepo.countActiveAlertsSince(Instant.now().minus(24, ChronoUnit.HOURS));
        long criticalCount = alertRepo.countBySeverityAndIsActiveTrue(FraudAlert.Severity.CRITICAL);
        List<FraudAlertResponse> recentAlerts = alertRepo.findRecentActive(PageRequest.of(0, 10))
            .stream()
            .map(this::toResponse)
            .collect(Collectors.toList());
        return FraudDashboardResponse.builder().totalActiveAlerts(totalActive).alertsLast24Hours(last24hAlerts).criticalAlerts(criticalCount).recentAlerts(recentAlerts).generatedAt(Instant.now()).build();
    }

    /* ------------------------------------------------------------------ */
    /*  Alert queries                                                       */
    /* ------------------------------------------------------------------ */
    @Transactional(readOnly = true)
    public Page<FraudAlertResponse> getAlerts(UUID groupId, String severity, Boolean active, int page, int size) {
        List<FraudAlert> all = alertRepo.findAllWithMemberAndGroup();
        List<FraudAlertResponse> filtered = all.stream()
            .filter(a -> groupId == null || (a.getGroup() != null && groupId.equals(a.getGroup().getId())))
            .filter(a -> severity == null || a.getSeverity().name().equalsIgnoreCase(severity))
            .filter(a -> active == null || active.equals(a.getIsActive()))
            .map(this::toResponse)
            .collect(Collectors.toList());
        int start = page * size;
        int end = Math.min(start + size, filtered.size());
        return new PageImpl<>(
            start >= filtered.size() ? List.of() : filtered.subList(start, end),
            PageRequest.of(page, size),
            filtered.size()
        );
    }

    @Transactional(readOnly = true)
    public FraudAlertResponse getAlertById(UUID alertId) {
        return alertRepo.findById(alertId)
            .map(this::toResponse)
            .orElseThrow(() -> new NoSuchElementException("Alert not found: " + alertId));
    }

    /* ------------------------------------------------------------------ */
    /*  Resolve an alert                                                    */
    /* ------------------------------------------------------------------ */
    @Transactional
    public FraudAlertResponse resolveAlert(UUID alertId, String resolutionNote, String actorId) {
        FraudAlert alert = alertRepo.findById(alertId).orElseThrow(() -> new NoSuchElementException("Alert not found: " + alertId));
        alert.setIsActive(false);
        alert.setResolvedBy(actorId);
        alert.setResolvedAt(Instant.now());
        alert.setResolutionNote(resolutionNote);
        alertRepo.save(alert);
        auditService.log(actorId, "FRAUD_ALERT_RESOLVED", "FraudAlert", alertId, null, null);
        return toResponse(alert);
    }

    /* ------------------------------------------------------------------ */
    /*  Block / Unblock account                                             */
    /* ------------------------------------------------------------------ */
    @Transactional
    public void blockAccount(UUID memberId, String reason, String actorId) {
        memberRepo.findById(memberId).ifPresent(m -> {
            m.setStatus(Member.MemberStatus.SUSPENDED);
            memberRepo.save(m);
            auditService.log(actorId, "MEMBER_BLOCKED", "Member", memberId, null, reason);
            log.warn("Member {} BLOCKED — {}", memberId, reason);
        });
    }

    @Transactional
    public void unblockAccount(UUID memberId, String actorId) {
        memberRepo.findById(memberId).ifPresent(m -> {
            m.setStatus(Member.MemberStatus.ACTIVE);
            memberRepo.save(m);
            auditService.log(actorId, "MEMBER_UNBLOCKED", "Member", memberId, null, null);
        });
    }

    /* ------------------------------------------------------------------ */
    /*  Internal fraud rules                                                */
    /* ------------------------------------------------------------------ */
    private void checkVelocity(UUID memberId, SyncPayloadRequest.TransactionEntry entry, Map<UUID, Long> recentCounts) {
        long recent = recentCounts.getOrDefault(memberId, 0L);
        if (recent >= velocityLimit) {
            FraudAlert alert = createAlert(memberId, entry, FraudAlert.Severity.CRITICAL, FraudAlert.AlertType.VELOCITY_VIOLATION, String.format("Member performed %d transactions in the last hour (limit: %d)", recent, velocityLimit));
            if (alert.getSeverity() == FraudAlert.Severity.CRITICAL) {
                blockAccount(memberId, "Velocity violation — auto-block", "SYSTEM");
            }
        }
    }

    private void checkRoundNumber(UUID memberId, SyncPayloadRequest.TransactionEntry entry, Map<UUID, BigDecimal> savingsSums) {
        BigDecimal avgSavings = savingsSums.get(memberId);
        if (avgSavings == null || avgSavings.compareTo(BigDecimal.ZERO) == 0) return;
        // Check if the amount is a round number (divisible by 100 with no remainder)
        boolean isRound = entry.getAmount().remainder(BigDecimal.valueOf(100)).compareTo(BigDecimal.ZERO) == 0;
        if (isRound) {
            // Check deviation from historical average
            BigDecimal avg = avgSavings.divide(BigDecimal.TEN, 4, RoundingMode.HALF_EVEN);
            BigDecimal deviation = entry.getAmount().subtract(avg).abs().divide(avg.max(BigDecimal.ONE), 4, RoundingMode.HALF_EVEN);
            if (deviation.compareTo(roundThreshold) > 0) {
                createAlert(memberId, entry, FraudAlert.Severity.MEDIUM, FraudAlert.AlertType.ROUND_NUMBER_ANOMALY, String.format("Round-number amount %.2f ETB deviates %.1f%% from average", entry.getAmount(), deviation.multiply(BigDecimal.valueOf(100))));
            }
        }
    }

    private void checkDuplicate(SyncPayloadRequest.TransactionEntry entry) {
        if (entry.getTxId() == null) return;
        
        UUID txId;
        try {
            txId = UUID.fromString(entry.getTxId());
        } catch (IllegalArgumentException ex) {
            // SECURITY: Malformed UUID format indicates potential tampering or structural attack.
            // Flag this immediately as a CRITICAL integrity violation instead of silently ignoring.
            UUID memberId = null;
            try {
                if (entry.getMemberId() != null) {
                    memberId = UUID.fromString(entry.getMemberId());
                }
            } catch (IllegalArgumentException ignored) {
                // Keep memberId null if also malformed
            }
            
            log.error("STRUCTURAL INTEGRITY BREACH: Malformed transaction ID format detected from member {} — potential tampering", memberId);
            createAlert(memberId, entry, FraudAlert.Severity.CRITICAL, FraudAlert.AlertType.INSIDER_FRAUD, 
                "Malformed transaction ID format '" + entry.getTxId() + "' — indicates data structural tampering or attack");
            return;
        }
        
        // Check for duplicate using the validated UUID
        if (txRepo.existsById(txId)) {
            createAlert(entry.getMemberId() != null ? UUID.fromString(entry.getMemberId()) : null, entry, FraudAlert.Severity.HIGH, FraudAlert.AlertType.DUPLICATE_TRANSACTION, "Transaction ID " + txId + " already exists in the ledger");
        }
    }

    private void checkUnusualWithdrawal(UUID memberId, SyncPayloadRequest.TransactionEntry entry, Map<UUID, BigDecimal> savingsSums) {
        if (!"WITHDRAWAL".equals(entry.getType())) return;
        BigDecimal avgSavings = savingsSums.get(memberId);
        if (avgSavings == null) return;
        BigDecimal threshold = avgSavings.multiply(BigDecimal.valueOf(3));
        if (entry.getAmount().compareTo(threshold) > 0) {
            createAlert(memberId, entry, FraudAlert.Severity.HIGH, FraudAlert.AlertType.UNUSUAL_WITHDRAWAL, String.format("Withdrawal %.2f ETB exceeds 3× average savings %.2f ETB", entry.getAmount(), avgSavings));
        }
    }

    private FraudAlert createAlert(UUID memberId, SyncPayloadRequest.TransactionEntry entry, FraudAlert.Severity severity, FraudAlert.AlertType type, String description) {
        FraudAlert alert = FraudAlert.builder().severity(severity).alertType(type).description(description).isActive(true).build();
        if (memberId != null) {
            memberRepo.findById(memberId).ifPresent(alert::setMember);
        }
        alert = alertRepo.save(alert);
        log.warn("FRAUD ALERT [{}] {}: {}", severity, type, description);

        if (alert.getMember() != null) {
            try {
                communicationService.sendTemplateSms(alert.getMember(), SmsTemplate.TemplateType.FRAUD_ALERT, Map.of(
                        "description", description
                ));
            } catch (Exception e) {
                // Already logged in CommunicationService
            }
        }

        return alert;
    }

    private Page<FraudAlertResponse> applyFilters(List<FraudAlert> all, String severity, Boolean active, Pageable pageable) {
        List<FraudAlertResponse> filtered = all.stream().filter(a -> severity == null || a.getSeverity().name().equalsIgnoreCase(severity)).filter(a -> active == null || a.getIsActive().equals(active)).sorted(Comparator.comparing(FraudAlert::getCreatedAt).reversed()).map(this::toResponse).collect(Collectors.toList());
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(start > filtered.size() ? List.of() : filtered.subList(start, end), pageable, filtered.size());
    }

    private FraudAlertResponse toResponse(FraudAlertRepository.FraudAlertSummaryView a) {
        return FraudAlertResponse.builder()
            .alertId(toUuid(a.getAlertId()))
            .memberId(toUuid(a.getMemberId()))
            .groupId(toUuid(a.getGroupId()))
            .severity(a.getSeverity())
            .alertType(a.getAlertType())
            .description(a.getDescription())
            .memberName(a.getMemberName())
            .resolvedBy(a.getResolvedBy())
                .resolvedAt(toInstant(a.getResolvedAt()))
            .resolutionNote(a.getResolutionNote())
            .isActive(Boolean.TRUE.equals(a.getIsActive()))
                .createdAt(toInstant(a.getCreatedAt()))
            .build();
    }

    private UUID toUuid(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof UUID uuid) {
            return uuid;
        }
        if (value instanceof byte[] bytes && bytes.length == 16) {
            java.nio.ByteBuffer buffer = java.nio.ByteBuffer.wrap(bytes);
            return new UUID(buffer.getLong(), buffer.getLong());
        }
        return UUID.fromString(value.toString());
    }

    private Instant toInstant(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof java.time.OffsetDateTime offsetDateTime) {
            return offsetDateTime.toInstant();
        }
        if (value instanceof java.sql.Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof java.util.Date date) {
            return date.toInstant();
        }
        return Instant.parse(value.toString());
    }

    private FraudAlertResponse toResponse(FraudAlert a) {
        return FraudAlertResponse.builder().alertId(a.getAlertId()).severity(a.getSeverity().name()).alertType(a.getAlertType().name()).description(a.getDescription()).isActive(a.getIsActive()).memberId(a.getMember() != null ? a.getMember().getId() : null).memberName(a.getMember() != null ? a.getMember().getFullName() : null).groupId(a.getGroup() != null ? a.getGroup().getId() : null).resolvedBy(a.getResolvedBy()).resolvedAt(a.getResolvedAt()).resolutionNote(a.getResolutionNote()).createdAt(a.getCreatedAt()).build();
    }

}
