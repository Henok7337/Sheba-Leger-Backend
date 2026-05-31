package com.shebaledger.core.service;

import com.shebaledger.core.config.FraudDetectionConfig;
import com.shebaledger.core.dto.response.FraudAlertResponse;
import com.shebaledger.core.dto.response.FraudDashboardResponse;
import com.shebaledger.core.entity.*;
import com.shebaledger.core.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import com.shebaledger.fraud_detection.engine.TransactionEvaluationEngine;
import com.shebaledger.fraud_detection.engine.FraudDataMapper;

/**
 * Real-time fraud detection and risk monitoring.
 *
 * <p>Lightweight heuristics evaluated on every incoming transaction (post-save):
 * <ol>
 *   <li>Velocity violation  — member exceeds N transactions per hour</li>
 *   <li>Round-number anomaly — exact round amount deviates from member's average contribution</li>
 *   <li>Unusual withdrawal  — single withdrawal > 3× average contribution</li>
 *   <li>Duplicate transaction — same txId already exists in the ledger</li>
 *   <li>Checksum tampering — transaction payload hash does not match</li>
 * </ol>
 * Alerts above CRITICAL severity auto-block the member if auto-block is enabled.
 * SMS notifications respect the configured cooldown window to prevent alert spam.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FraudService {

    private final FraudAlertRepository alertRepo;
    private final MemberRepository memberRepo;
    private final VSLAGroupRepository groupRepo;
    private final AuditService auditService;
    private final CommunicationService communicationService;
    private final TransactionEvaluationEngine transactionEvaluationEngine;
    private final FraudDataMapper fraudDataMapper;
    private final FraudDetectionConfig fraudConfig;

    // -----------------------------------------------------------------------
    //  Lightweight heuristic checks — called from SyncService after save
    // -----------------------------------------------------------------------

    @Transactional
    public void analyzeIncomingTransaction(Transaction tx,
                                           Map<UUID, BigDecimal> savingsSums,
                                           Map<UUID, Long> savingsCounts,
                                           Map<UUID, Long> recentCounts) {
        if (tx.getMember() == null) return;
        UUID memberId = tx.getMember().getId();

        checkVelocity(tx, recentCounts);
        checkRoundNumber(tx, savingsSums, savingsCounts);
        checkUnusualWithdrawal(tx, savingsSums, savingsCounts);
        // Note: duplicate-UUID detection is handled by SyncService conflict resolution before save.
        // Running existsById post-save would always return true and generate false positives.
    }

    /** Flags a checksum mismatch as a CRITICAL tamper event. */
    @Transactional
    public void flagChecksumTampering(UUID memberId, String rawTxId) {
        String description = "Checksum mismatch on transaction '" + rawTxId
                + "' — payload was altered before upload.";
        log.error("CHECKSUM TAMPER: member={} txId={}", memberId, rawTxId);

        FraudAlert alert = FraudAlert.builder()
                .alertType(FraudAlert.AlertType.INSIDER_FRAUD)
                .severity(FraudAlert.Severity.CRITICAL)
                .description(description)
                .isActive(true)
                .build();

        if (memberId != null) {
            memberRepo.findById(memberId).ifPresent(m -> {
                alert.setMember(m);
                alert.setGroup(m.getGroup());
            });
        }
        alertRepo.save(alert);
        sendAlertSms(memberId, alert, description);
    }

    /**
     * Runs full AI engine analysis asynchronously after sync completes.
     * Context is pre-extracted (payload map) to avoid lazy-loading issues across thread boundaries.
     */
    @Async
    public void runAdvancedAnalysisOnPayload(Map<String, Object> payload, Transaction transaction) {
        try {
            transactionEvaluationEngine.evaluate(payload, transaction);
        } catch (Exception ex) {
            log.error("Advanced fraud analysis failed for tx {}: {}", payload.get("txId"), ex.getMessage());
        }
    }

    /** Maps a Transaction to a fraud detection payload (called before async handoff). */
    public Map<String, Object> mapTransactionToPayload(Transaction transaction) {
        return fraudDataMapper.mapTransaction(transaction);
    }

    // -----------------------------------------------------------------------
    //  Dashboard and alert queries
    // -----------------------------------------------------------------------

    @Transactional(readOnly = true)
    public FraudDashboardResponse getDashboard() {
        long totalActive   = alertRepo.countActiveAlertsSince(Instant.EPOCH);
        long last24h       = alertRepo.countActiveAlertsSince(Instant.now().minus(24, ChronoUnit.HOURS));
        long criticalCount = alertRepo.countBySeverityAndIsActiveTrue(FraudAlert.Severity.CRITICAL);
        List<FraudAlertResponse> recent = alertRepo
                .findRecentActiveAlertSummaries(PageRequest.of(0, 10))
                .stream().map(this::toResponse).collect(Collectors.toList());
        return FraudDashboardResponse.builder()
                .totalActiveAlerts(totalActive)
                .alertsLast24Hours(last24h)
                .criticalAlerts(criticalCount)
                .recentAlerts(recent)
                .generatedAt(Instant.now())
                .build();
    }

    @Transactional(readOnly = true)
    public Page<FraudAlertResponse> getAlerts(UUID groupId, String severity, Boolean active, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        List<FraudAlertResponse> filtered = alertRepo.findAlertSummaries(groupId, severity, active)
                .stream().map(this::toResponse).collect(Collectors.toList());
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), filtered.size());
        return new PageImpl<>(start >= filtered.size() ? List.of() : filtered.subList(start, end), pageable, filtered.size());
    }

    @Transactional(readOnly = true)
    public FraudAlertResponse getAlertById(UUID alertId) {
        return alertRepo.findDetailedByAlertId(alertId)
                .map(this::toResponse)
                .orElseThrow(() -> new NoSuchElementException("Alert not found: " + alertId));
    }

    // -----------------------------------------------------------------------
    //  Resolve / block / unblock
    // -----------------------------------------------------------------------

    @Transactional
    public FraudAlertResponse resolveAlert(UUID alertId, String resolutionNote, String actorId) {
        FraudAlert alert = alertRepo.findById(alertId)
                .orElseThrow(() -> new NoSuchElementException("Alert not found: " + alertId));
        alert.setIsActive(false);
        alert.setResolvedBy(actorId);
        alert.setResolvedAt(Instant.now());
        alert.setResolutionNote(resolutionNote);
        alertRepo.save(alert);
        auditService.log(actorId, "FRAUD_ALERT_RESOLVED", "FraudAlert", alertId, null, null);
        return toResponse(alert);
    }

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

    // -----------------------------------------------------------------------
    //  Internal heuristic rules
    // -----------------------------------------------------------------------

    private void checkVelocity(Transaction tx, Map<UUID, Long> recentCounts) {
        UUID memberId = tx.getMember().getId();
        long recent = recentCounts.getOrDefault(memberId, 0L);
        if (recent >= fraudConfig.getVelocityLimit()) {
            String desc = String.format("Member performed %d transactions in the last hour (limit: %d)",
                recent, fraudConfig.getVelocityLimit());
            FraudAlert alert = createAlert(tx, FraudAlert.Severity.CRITICAL, FraudAlert.AlertType.VELOCITY_VIOLATION, desc);
            if (fraudConfig.getAutoBlockScore() > 0) {
                blockAccount(memberId, "Velocity violation — auto-block", "SYSTEM");
            }
        }
    }

    private void checkRoundNumber(Transaction tx, Map<UUID, BigDecimal> savingsSums, Map<UUID, Long> savingsCounts) {
        UUID memberId = tx.getMember().getId();
        BigDecimal totalSavings = savingsSums.get(memberId);
        if (totalSavings == null || totalSavings.compareTo(BigDecimal.ZERO) == 0) return;

        long count = savingsCounts.getOrDefault(memberId, 1L);
        BigDecimal avg = totalSavings.divide(BigDecimal.valueOf(count), 4, RoundingMode.HALF_EVEN);
        if (avg.compareTo(BigDecimal.ONE) < 0) return;

        boolean isRound = tx.getAmount().remainder(BigDecimal.valueOf(100)).compareTo(BigDecimal.ZERO) == 0;
        if (isRound) {
            BigDecimal deviation = tx.getAmount().subtract(avg).abs()
                    .divide(avg, 4, RoundingMode.HALF_EVEN);
            if (deviation.compareTo(fraudConfig.getRoundNumberThreshold()) > 0) {
                createAlert(tx, FraudAlert.Severity.MEDIUM, FraudAlert.AlertType.ROUND_NUMBER_ANOMALY,
                    String.format("Round-number amount %.2f ETB deviates %.1f%% from member average %.2f ETB",
                        tx.getAmount(), deviation.multiply(BigDecimal.valueOf(100)), avg));
            }
        }
    }

    private void checkUnusualWithdrawal(Transaction tx, Map<UUID, BigDecimal> savingsSums, Map<UUID, Long> savingsCounts) {
        if (tx.getType() != Transaction.TransactionType.WITHDRAWAL) return;
        UUID memberId = tx.getMember().getId();
        BigDecimal totalSavings = savingsSums.get(memberId);
        if (totalSavings == null) return;

        long count = savingsCounts.getOrDefault(memberId, 1L);
        BigDecimal avg = totalSavings.divide(BigDecimal.valueOf(count), 4, RoundingMode.HALF_EVEN);
        BigDecimal threshold = avg.multiply(BigDecimal.valueOf(3));

        if (tx.getAmount().compareTo(threshold) > 0) {
            createAlert(tx, FraudAlert.Severity.HIGH, FraudAlert.AlertType.UNUSUAL_WITHDRAWAL,
                String.format("Withdrawal %.2f ETB exceeds 3× average contribution %.2f ETB",
                    tx.getAmount(), avg));
        }
    }

    // -----------------------------------------------------------------------
    //  Alert construction
    // -----------------------------------------------------------------------

    private FraudAlert createAlert(Transaction tx, FraudAlert.Severity severity,
                                   FraudAlert.AlertType type, String description) {
        FraudAlert alert = FraudAlert.builder()
                .severity(severity)
                .alertType(type)
                .description(description)
                .isActive(true)
                .build();

        if (tx.getMember() != null) {
            alert.setMember(tx.getMember());
            alert.setGroup(tx.getMember().getGroup());
        }
        alert.setTransaction(tx);

        alert = alertRepo.save(alert);
        log.warn("FRAUD ALERT [{}] {}: {}", severity, type, description);

        sendAlertSms(tx.getMember() != null ? tx.getMember().getId() : null, alert, description);
        return alert;
    }

    private void sendAlertSms(UUID memberId, FraudAlert alert, String description) {
        if (alert.getMember() == null) return;
        try {
            // Enforce cooldown — skip SMS if a recent alert was already sent to this member
            Instant cooldownCutoff = Instant.now().minus(fraudConfig.getAlertCooldownMinutes(), ChronoUnit.MINUTES);
            long recentCount = memberId != null
                    ? alertRepo.countByMember_IdAndCreatedAtAfter(memberId, cooldownCutoff)
                    : 1L;
            if (recentCount <= 1) { // only the alert we just saved
                communicationService.sendTemplateSms(alert.getMember(), SmsTemplate.TemplateType.FRAUD_ALERT,
                        Map.of("description", description));
            }
        } catch (Exception e) {
            // SMS failure must not break the fraud detection flow
        }
    }

    // -----------------------------------------------------------------------
    //  Response mapping helpers
    // -----------------------------------------------------------------------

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

    private FraudAlertResponse toResponse(FraudAlert a) {
        return FraudAlertResponse.builder()
                .alertId(a.getAlertId())
                .severity(a.getSeverity().name())
                .alertType(a.getAlertType().name())
                .description(a.getDescription())
                .isActive(a.getIsActive())
                .memberId(a.getMember() != null ? a.getMember().getId() : null)
                .memberName(a.getMember() != null ? a.getMember().getFullName() : null)
                .groupId(a.getGroup() != null ? a.getGroup().getId() : null)
                .resolvedBy(a.getResolvedBy())
                .resolvedAt(a.getResolvedAt())
                .resolutionNote(a.getResolutionNote())
                .createdAt(a.getCreatedAt())
                .build();
    }

    private UUID toUuid(Object value) {
        if (value == null) return null;
        if (value instanceof UUID uuid) return uuid;
        if (value instanceof byte[] bytes && bytes.length == 16) {
            java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(bytes);
            return new UUID(buf.getLong(), buf.getLong());
        }
        return UUID.fromString(value.toString());
    }

    private Instant toInstant(Object value) {
        if (value == null) return null;
        if (value instanceof Instant i) return i;
        if (value instanceof java.time.OffsetDateTime odt) return odt.toInstant();
        if (value instanceof java.sql.Timestamp ts) return ts.toInstant();
        if (value instanceof java.util.Date d) return d.toInstant();
        return Instant.parse(value.toString());
    }
}
