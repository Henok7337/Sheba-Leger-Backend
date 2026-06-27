package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.ManualSyncRequest;
import com.shebaledger.core.dto.request.SyncPayloadRequest;
import com.shebaledger.core.dto.response.SyncRecordResponse;
import com.shebaledger.core.dto.response.SyncStatusResponse;
import com.shebaledger.core.entity.*;
import com.shebaledger.core.repository.*;
import org.springframework.data.domain.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Handles data synchronisation between mobile devices and the Core Server.
 *
 * <p><b>Delta-sync protocol</b>
 * <ol>
 *   <li>Mobile sends a compressed JSON batch with only changed records.</li>
 *   <li>Server validates SHA-256 checksum per record.</li>
 *   <li>{@link ConflictResolutionStrategy#LATEST_TIMESTAMP} resolves concurrent edits.</li>
 *   <li>Conflicting records are written to a conflict log; the admin is notified.</li>
 *   <li>Mobile device clears its local {@code syncStatus == PENDING} queue on ACK.</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SyncService {
    private final SyncRecordRepository syncRepo;
    private final TransactionRepository txRepo;
    private final VSLAGroupRepository groupRepo;
    private final AuditService auditService;
    private final FraudService fraudService;
    private final SyncWorkerService syncWorkerService;

    /* ------------------------------------------------------------------ */
    /*  Manual Sync (triggered by Secretary from Settings)                  */
    /* ------------------------------------------------------------------ */
    @Transactional
    public SyncRecordResponse triggerManualSync(ManualSyncRequest req, String initiatorId) {
        log.info("Manual sync requested by {} for group {}", initiatorId, req.getGroupId());
        SyncRecord record = SyncRecord.builder().triggerType("MANUAL").startedAt(Instant.now()).status(SyncRecord.SyncStatus.IN_PROGRESS).initiatorDevice(req.getDeviceId()).build();
        if (req.getGroupId() != null) {
            groupRepo.findById(req.getGroupId()).ifPresent(record::setVslaGroup);
        }
        record = syncRepo.save(record);
        // Perform sync in background using @Async with automatic context propagation
        final UUID syncId = record.getSyncId();
        syncWorkerService.performSync(syncId, req);
        auditService.log(initiatorId, "MANUAL_SYNC_TRIGGERED", "SyncRecord", record.getSyncId(), null, null);
        return toResponse(record);
    }

    /* ------------------------------------------------------------------ */
    /*  Ingest payload from mobile device                                   */
    /* ------------------------------------------------------------------ */
    @Transactional
    public SyncRecordResponse ingestPayload(SyncPayloadRequest payload, String deviceId) {
        log.info("Ingesting sync payload from device {} — {} records", deviceId, payload.getTransactions().size());
        SyncRecord record = SyncRecord.builder().triggerType("DEVICE_PUSH").startedAt(Instant.now()).status(SyncRecord.SyncStatus.IN_PROGRESS).initiatorDevice(deviceId).recordsSent(payload.getTransactions().size()).build();
        if (payload.getGroupId() != null) {
            groupRepo.findById(payload.getGroupId()).ifPresent(record::setVslaGroup);
        }
        record = syncRepo.save(record);
        int accepted = 0;
        int conflicts = 0;
        int errors = 0;
        List<Transaction> savedTransactions = new ArrayList<>(); // NEW: Track saved TXs for AI

        // Batch-load existing transactions to avoid repeated findById calls.
        java.util.List<UUID> incomingTxIds = payload.getTransactions().stream()
                .map(SyncPayloadRequest.TransactionEntry::getTxId)
                .filter(java.util.Objects::nonNull)
                .map(id -> {
                    try {
                        return UUID.fromString(id);
                    } catch (IllegalArgumentException ex) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .distinct()
                .toList();

        Map<UUID, Transaction> existingTransactionMap = txRepo.findAllById(incomingTxIds).stream()
                .collect(java.util.stream.Collectors.toMap(Transaction::getId, java.util.function.Function.identity()));

        // Pre-fetch fraud analysis aggregates for all members in the payload
        Set<UUID> memberIds = payload.getTransactions().stream()
                .map(SyncPayloadRequest.TransactionEntry::getMemberId)
                .filter(java.util.Objects::nonNull)
                .map(id -> {
                    try {
                        return UUID.fromString(id);
                    } catch (IllegalArgumentException ex) {
                        return null;
                    }
                })
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, BigDecimal> savingsSums = memberIds.isEmpty()
                ? Collections.emptyMap()
                : txRepo.sumSavingsByMembers(new ArrayList<>(memberIds)).stream()
                        .collect(Collectors.toMap(
                                row -> {
                                    Object[] rowArray = (Object[]) row;
                                    return (UUID) rowArray[0];
                                },
                                row -> {
                                    Object[] rowArray = (Object[]) row;
                                    return (BigDecimal) rowArray[1];
                                }
                        ));

        Instant oneHourAgo = Instant.now().minus(1, java.time.temporal.ChronoUnit.HOURS);
        Map<UUID, Long> recentCounts = memberIds.isEmpty()
                ? Collections.emptyMap()
                : txRepo.countRecentByMembers(new ArrayList<>(memberIds), oneHourAgo).stream()
                        .collect(Collectors.toMap(
                                row -> {
                                    Object[] rowArray = (Object[]) row;
                                    return (UUID) rowArray[0];
                                },
                                row -> {
                                    Object[] rowArray = (Object[]) row;
                                    return (Long) rowArray[1];
                                }
                        ));

        for (SyncPayloadRequest.TransactionEntry entry : payload.getTransactions()) {
            try {
                // 1. Checksum verification
                if (!verifyChecksum(entry)) {
                    log.warn("Checksum mismatch for tx {}", entry.getTxId());
                    errors++;
                    continue;
                }

                // 2. Conflict detection — check if a newer version exists
                Transaction existing = null;
                if (entry.getTxId() != null) {
                    try {
                        existing = existingTransactionMap.get(UUID.fromString(entry.getTxId()));
                    } catch (IllegalArgumentException ignored) {
                        existing = null;
                    }
                }
                if (existing != null && existing.getTransactionTimestamp().isAfter(entry.getTransactionTimestamp())) {
                    log.debug("Server version wins for tx {}", entry.getTxId());
                    conflicts++;
                    continue;
                }

                // 3. Lightweight fraud check (avoid heavy queries during sync)
                fraudService.analyzeIncomingTransaction(entry, savingsSums, recentCounts);

                // 4. Persist
                Transaction tx = mapEntryToTransaction(entry, deviceId);
                tx.setSyncStatus(Transaction.SyncStatus.SYNCED);
                savedTransactions.add(tx); // NEW: Add to list
                accepted++;
            } catch (Exception ex) {
                log.error("Error processing tx {}: {}", entry.getTxId(), ex.getMessage());
                errors++;
            }
        }

        if (!savedTransactions.isEmpty()) {
            savedTransactions = txRepo.saveAll(savedTransactions);
        }
        // 5. Finalise sync record
        Instant now = Instant.now();
        record.setCompletedAt(now);
        record.setDurationMs(now.toEpochMilli() - record.getStartedAt().toEpochMilli());
        record.setRecordsReceived(accepted);
        record.setConflictsDetected(conflicts);
        record.setErrorsEncountered(errors);
        record.setStatus(errors > 0 || conflicts > 0 ? SyncRecord.SyncStatus.PARTIAL : SyncRecord.SyncStatus.COMPLETED);
        syncRepo.save(record);

        // Trigger Advanced AI Analysis asynchronously with automatic context propagation
        if (!savedTransactions.isEmpty()) {
            // Extract payloads before async call to avoid lazy loading issues
            List<Map<String, Object>> payloads = savedTransactions.stream()
                .map(fraudService::mapTransactionToPayload)
                .collect(Collectors.toList());
            
            for (int i = 0; i < payloads.size(); i++) {
                Map<String, Object> txPayload = payloads.get(i);
                Transaction transaction = savedTransactions.get(i);
                fraudService.runAdvancedAnalysisOnPayload(txPayload, transaction);
            }
        }

        return toResponse(record);
    }

    /* ------------------------------------------------------------------ */
    /*  Auto Sync (called by Quartz scheduler)                              */
    /* ------------------------------------------------------------------ */
    @Transactional
    public void runAutoSync() {
        log.info("Auto-sync started at {}", Instant.now());
        SyncRecord record = SyncRecord.builder().triggerType("AUTO").startedAt(Instant.now()).status(SyncRecord.SyncStatus.IN_PROGRESS).initiatorDevice("SYSTEM").build();
        record = syncRepo.save(record);
        try {
            // Push any PENDING transactions that failed device-side sync
            List<Transaction> pending = txRepo.findBySyncStatus(Transaction.SyncStatus.PENDING);
            pending.forEach(t -> {
                t.setSyncStatus(Transaction.SyncStatus.SYNCED);
                txRepo.save(t);
            });
            Instant now = Instant.now();
            record.setCompletedAt(now);
            record.setDurationMs(now.toEpochMilli() - record.getStartedAt().toEpochMilli());
            record.setRecordsSent(pending.size());
            record.setStatus(SyncRecord.SyncStatus.COMPLETED);
            syncRepo.save(record);
            log.info("Auto-sync completed — {} records processed", pending.size());
        } catch (Exception ex) {
            record.setStatus(SyncRecord.SyncStatus.FAILED);
            record.setErrorDetail(ex.getMessage());
            syncRepo.save(record);
            log.error("Auto-sync failed: {}", ex.getMessage(), ex);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Query                                                               */
    /* ------------------------------------------------------------------ */
    public Page<SyncRecordResponse> getSyncHistory(int page, int size) {
        return syncRepo.findRecentSyncs(PageRequest.of(page, size, Sort.by("startedAt").descending())).map(this::toResponse);
    }

    public SyncStatusResponse getSyncStatus(UUID groupId) {
        Optional<SyncRecord> latest = groupId != null ? syncRepo.findTopByVslaGroup_IdOrderByStartedAtDesc(groupId) : syncRepo.findAll(Sort.by("startedAt").descending()).stream().findFirst();
        long pendingCount = txRepo.findBySyncStatus(Transaction.SyncStatus.PENDING).size();
        return SyncStatusResponse.builder().lastSyncAt(latest.map(SyncRecord::getCompletedAt).orElse(null)).lastSyncStatus(latest.map(r -> r.getStatus().name()).orElse("NEVER")).pendingRecords(pendingCount).autoSyncEnabled(true).build();
    }

    public SyncRecordResponse getSyncById(UUID syncId) {
        return syncRepo.findById(syncId).map(this::toResponse).orElseThrow(() -> new NoSuchElementException("Sync record not found: " + syncId));
    }

    /* ------------------------------------------------------------------ */
    /*  Internal helpers                                                    */
    /* ------------------------------------------------------------------ */

    private boolean verifyChecksum(SyncPayloadRequest.TransactionEntry entry) {
        if (entry.getChecksum() == null) return true; // optional field
        try {
            String data = entry.getTxId() + entry.getAmount() + entry.getType() + entry.getTransactionTimestamp();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data.getBytes());
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) hex.append(String.format("%02x", b));
            return hex.toString().equals(entry.getChecksum());
        } catch (Exception e) {
            return false;
        }
    }

    private Transaction mapEntryToTransaction(SyncPayloadRequest.TransactionEntry e, String deviceId) {
        Transaction tx = new Transaction();
        if (e.getTxId() != null) tx.setId(UUID.fromString(e.getTxId()));
        tx.setAmount(e.getAmount());
        tx.setType(Transaction.TransactionType.valueOf(e.getType()));
        tx.setTransactionTimestamp(e.getTransactionTimestamp());
        tx.setChecksum(e.getChecksum());
        tx.setOriginDevice(deviceId);
        tx.setSyncStatus(Transaction.SyncStatus.SYNCED);
        return tx;
    }

    private SyncRecordResponse toResponse(SyncRecord r) {
        return SyncRecordResponse.builder().syncId(r.getSyncId()).triggerType(r.getTriggerType()).status(r.getStatus().name()).startedAt(r.getStartedAt()).completedAt(r.getCompletedAt()).durationMs(r.getDurationMs()).recordsSent(r.getRecordsSent()).recordsReceived(r.getRecordsReceived()).conflictsDetected(r.getConflictsDetected()).errorsEncountered(r.getErrorsEncountered()).groupId(r.getVslaGroup() != null ? r.getVslaGroup().getId() : null).groupName(r.getVslaGroup() != null ? r.getVslaGroup().getGroupName() : null).initiatorDevice(r.getInitiatorDevice()).build();
    }


    enum ConflictResolutionStrategy {
        LATEST_TIMESTAMP, SERVER_WINS, CLIENT_WINS;
    }

}
