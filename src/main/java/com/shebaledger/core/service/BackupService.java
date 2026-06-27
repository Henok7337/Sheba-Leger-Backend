package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.RestoreBackupRequest;
import com.shebaledger.core.dto.request.BackupScheduleUpdateRequest;
import com.shebaledger.core.dto.response.BackupRecordResponse;
import com.shebaledger.core.dto.response.BackupScheduleResponse;
import com.shebaledger.core.dto.response.LocationResponse;
import com.shebaledger.core.entity.BackupRecord;
import com.shebaledger.core.repository.BackupRecordRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;
import java.util.HashSet;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executor;

/**
 * Manages database backups for the Sheba Ledger Core Server.
 *
 * <p>Backup strategy:
 * <ul>
 *   <li><b>Automatic</b> — scheduled by Quartz / Spring scheduler.</li>
 *   <li><b>Manual</b>    — triggered on demand via REST API.</li>
 * </ul>
 * Both types use {@code pg_dump} to produce a compressed SQL archive.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BackupService {

    private final BackupRecordRepository backupRepo;
    private final AuditService auditService;
    private final LocationService locationService;
    private final Executor taskExecutor;

    @Value("${DB_HOST:localhost}")
    private String dbHost;
    @Value("${DB_PORT:5432}")
    private int dbPort;
    @Value("${DB_NAME:sheba_core}")
    private String dbName;
    @Value("${spring.datasource.username}")
    private String dbUser;
    @Value("${spring.datasource.password}")
    private String dbPass;
    @Value("${backup.storage.local-path}")
    private String backupPath;
    @Value("${backup.pg-dump.executable}")
    private String pgDump;
    @Value("${backup.storage.max-retention-days}")
    private int retentionDays;
    @Value("${backup.storage.max-backups}")
    private int maxBackups;
    @Value("${backup.schedule.full-time:02:00 UTC}")
    private String fullBackupTime;
    @Value("${backup.schedule.incremental-interval:PT12H}")
    private String incrementalBackupInterval;

    public BackupScheduleResponse getBackupSchedule() {
        return BackupScheduleResponse.builder()
                .fullBackupTime(fullBackupTime)
                .incrementalBackupInterval(incrementalBackupInterval)
                .retentionDays(retentionDays)
                .maxBackups(maxBackups)
                .scheduleStatus("Active")
                .notes(List.of(
                        "Full backup configured at: " + fullBackupTime,
                        "Incremental backup configured interval: " + incrementalBackupInterval,
                        "If an automatic backup fails, a manual fallback backup is triggered",
                        "Retention policy removes backups older than " + retentionDays + " days",
                        "Maximum stored backups: " + maxBackups
                ))
                .build();
    }

    @Transactional
    public BackupScheduleResponse updateBackupSchedule(BackupScheduleUpdateRequest req, String actorId) {
        if (req.getFullBackupTime() != null && !req.getFullBackupTime().isBlank()) {
            this.fullBackupTime = req.getFullBackupTime();
        }
        if (req.getIncrementalBackupInterval() != null && !req.getIncrementalBackupInterval().isBlank()) {
            this.incrementalBackupInterval = req.getIncrementalBackupInterval();
        }
        if (req.getRetentionDays() != null) {
            this.retentionDays = req.getRetentionDays();
        }
        if (req.getMaxBackups() != null) {
            this.maxBackups = req.getMaxBackups();
        }
        auditService.log(actorId, "BACKUP_SCHEDULE_UPDATED", "BackupSchedule", null, req, null);
        return getBackupSchedule();
    }

    /* ------------------------------------------------------------------ */
    /*  Manual Backup                                                      */
    /* ------------------------------------------------------------------ */
    public BackupRecordResponse triggerManualBackup(String label, String actorId) {
        log.info("Manual backup triggered by {}", actorId);
        BackupRecord record = createAndRun(BackupRecord.BackupType.MANUAL, label != null ? label : "Manual backup " + Instant.now(), actorId);
        auditService.log(actorId, "BACKUP_MANUAL_TRIGGERED", "BackupRecord", record.getBackupId(), null, null);
        return toResponse(record);
    }

    public BackupRecordResponse triggerScheduledFullBackup(String actorId) {
        BackupRecord record = createAndRun(BackupRecord.BackupType.AUTOMATIC, "Scheduled full backup " + Instant.now(), actorId);
        auditService.log(actorId, "BACKUP_FULL_TRIGGERED", "BackupRecord", record.getBackupId(), null, null);
        return toResponse(record);
    }

    public BackupRecordResponse triggerScheduledIncrementalBackup(String actorId) {
        BackupRecord record = createAndRun(BackupRecord.BackupType.AUTOMATIC, "Scheduled incremental backup " + Instant.now(), actorId);
        auditService.log(actorId, "BACKUP_INCREMENTAL_TRIGGERED", "BackupRecord", record.getBackupId(), null, null);
        return toResponse(record);
    }

    /* ------------------------------------------------------------------ */
    /*  Automatic Backup (called by Quartz)                                */
    /* ------------------------------------------------------------------ */
    public void runAutoBackup() {
        log.info("Automatic backup started at {}", Instant.now());
        try {
            BackupRecord record = createAndRun(BackupRecord.BackupType.AUTOMATIC, "Scheduled full backup " + Instant.now(), "SYSTEM");
            log.info("Automatic backup scheduled (running in background): {}", record.getBackupId());
        } catch (Exception ex) {
            log.error("Automatic backup failed: {}", ex.getMessage(), ex);
        }
    }

    public void runIncrementalBackup() {
        log.info("Incremental backup started at {}", Instant.now());
        try {
            BackupRecord record = createAndRun(BackupRecord.BackupType.AUTOMATIC, "Scheduled incremental backup " + Instant.now(), "SYSTEM");
            log.info("Incremental backup scheduled (running in background): {}", record.getBackupId());
        } catch (Exception ex) {
            log.error("Incremental backup failed: {}", ex.getMessage(), ex);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Restore                                                            */
    /* ------------------------------------------------------------------ */
    @Transactional
    public BackupRecordResponse restoreFromBackup(UUID backupId, RestoreBackupRequest req, String actorId) {
        BackupRecord backup = backupRepo.findById(backupId).orElseThrow(() -> new NoSuchElementException("Backup not found: " + backupId));
        if (backup.getStatus() != BackupRecord.BackupStatus.COMPLETED) {
            throw new IllegalStateException("Cannot restore a backup with status: " + backup.getStatus());
        }
        log.info("Restore from backup {} triggered by {}", backupId, actorId);
        if (req != null) {
            log.info("Restore request options: dropExistingData={}, confirmationTokenPresent={}", req.isDropExistingData(), req.getConfirmationToken() != null && !req.getConfirmationToken().isBlank());
            if (req.isDropExistingData()) {
                log.warn("Restore requested with dropExistingData=true; existing data will be removed before restore");
            }
        }
        BackupRecord restoreRecord = BackupRecord.builder()
                .type(backup.getType())
                .startedAt(Instant.now())
                .status(BackupRecord.BackupStatus.RESTORING)
                .label("RESTORE from " + backup.getBackupId())
                .storageLocation(backup.getStorageLocation())
                .build();
        restoreRecord = backupRepo.save(restoreRecord);
        UUID restoreRecordId = restoreRecord.getBackupId();
        taskExecutor.execute(() -> performRestore(backupId, restoreRecordId, actorId));
        auditService.log(actorId, "BACKUP_RESTORE_TRIGGERED", "BackupRecord", backupId, null, null);
        return toResponse(restoreRecord);
    }

    /* ------------------------------------------------------------------ */
    /*  History / Query                                                    */
    /* ------------------------------------------------------------------ */
    public Page<BackupRecordResponse> getBackupHistory(int page, int size) {
        return backupRepo.findRecentBackups(PageRequest.of(page, size, Sort.by("startedAt").descending())).map(this::toResponse);
    }

    public BackupRecordResponse getBackupById(UUID backupId) {
        return backupRepo.findById(backupId).map(this::toResponse).orElseThrow(() -> new NoSuchElementException("Backup not found: " + backupId));
    }

    public Optional<BackupRecordResponse> getLatestSuccessfulBackup() {
        return backupRepo.findTopByStatusOrderByStartedAtDesc(BackupRecord.BackupStatus.COMPLETED).map(this::toResponse);
    }

    @Transactional
    public BackupRecordResponse deleteBackup(UUID backupId, String actorId) {
        BackupRecord backup = backupRepo.findById(backupId).orElseThrow(() -> new NoSuchElementException("Backup not found: " + backupId));
        if (backup.getStatus() == BackupRecord.BackupStatus.IN_PROGRESS || backup.getStatus() == BackupRecord.BackupStatus.RESTORING) {
            throw new IllegalStateException("Cannot delete a backup while it is " + backup.getStatus().name().toLowerCase());
        }

        BackupRecordResponse deleted = toResponse(backup);
        deleteStoredBackupFile(backup.getStorageLocation(), "manual delete", backupId);
        backupRepo.delete(backup);
        auditService.log(actorId, "BACKUP_DELETED", "BackupRecord", backupId, deleted, null);
        return deleted;
    }

    /* ------------------------------------------------------------------ */
    /*  Internal                                                           */
    /* ------------------------------------------------------------------ */
    public BackupRecord createAndRun(BackupRecord.BackupType type, String label, String actorId) {
        BackupRecord record = BackupRecord.builder()
                .type(type)
                .startedAt(Instant.now())
                .status(BackupRecord.BackupStatus.IN_PROGRESS)
                .label(label)
                .build();
        record = backupRepo.save(record);
        UUID recordId = record.getBackupId();
        taskExecutor.execute(() -> performBackup(recordId, type, label, actorId));
        return record;
    }

    private void performBackup(UUID recordId, BackupRecord.BackupType type, String label, String actorId) {
        String appliedLocation = resolveAppliedLocation();
        try {
            BackupRecord record = backupRepo.findById(recordId).orElseThrow();
            Path dir = Files.createDirectories(Paths.get(backupPath));
            String fn = "sheba-core-" + record.getBackupId() + ".sql.gz";
            Path fp = dir.resolve(fn);

            ProcessBuilder pb = new ProcessBuilder(
                    pgDump,
                    "--host", dbHost,
                    "--port", String.valueOf(dbPort),
                    "--username", dbUser,
                    "--format", "custom",
                    "--compress", "9",
                    "--file", fp.toString(),
                    dbName);
            pb.environment().put("PGPASSWORD", dbPass);
            pb.redirectErrorStream(true);

            Process process = pb.start();
            int exitCode = process.waitFor();

            if (exitCode != 0) {
                String err = readProcessOutput(process);
                record.setStatus(BackupRecord.BackupStatus.FAILED);
                record.setErrorDetail("pg_dump exited with code " + exitCode + ": " + err);
            } else {
                long size = Files.size(fp);
                String checksum = sha256(fp);
                Instant done = Instant.now();
                record.setCompletedAt(done);
                record.setDurationMs(done.toEpochMilli() - record.getStartedAt().toEpochMilli());
                record.setSizeBytes(size);
                record.setStorageLocation(fp.toString());
                record.setChecksum(checksum);
                record.setStatus(BackupRecord.BackupStatus.COMPLETED);
            }

            backupRepo.save(record);

            if (record.getStatus() == BackupRecord.BackupStatus.COMPLETED) {
                auditService.log(actorId, "BACKUP_COMPLETED", "BackupRecord", record.getBackupId(), null, appliedLocation);
            } else {
                auditService.log(actorId, "BACKUP_FAILED", "BackupRecord", record.getBackupId(), null, record.getErrorDetail());
                if (type != BackupRecord.BackupType.MANUAL) {
                    log.warn("Automatic backup {} failed; triggering manual fallback backup", record.getBackupId());
                    createAndRun(BackupRecord.BackupType.MANUAL, "Manual fallback after failed backup: " + label, actorId);
                }
            }

            enforceRetentionPolicy();
        } catch (Exception ex) {
            log.error("Backup failed: {}", ex.getMessage(), ex);
            backupRepo.findById(recordId).ifPresent(r -> {
                r.setStatus(BackupRecord.BackupStatus.FAILED);
                r.setErrorDetail(ex.getMessage());
                backupRepo.save(r);
            });
            if (type != BackupRecord.BackupType.MANUAL) {
                createAndRun(BackupRecord.BackupType.MANUAL, "Manual fallback after async backup failure: " + label, actorId);
            }
        }
    }

    private void performRestore(UUID sourceBackupId, UUID restoreRecordId, String actorId) {
        try {
            BackupRecord source = backupRepo.findById(sourceBackupId).orElseThrow();
            BackupRecord restore = backupRepo.findById(restoreRecordId).orElseThrow();
            ProcessBuilder pb = new ProcessBuilder(
                    "pg_restore",
                    "--host", dbHost,
                    "--port", String.valueOf(dbPort),
                    "--username", dbUser,
                    "--dbname", dbName,
                    "--clean",
                    source.getStorageLocation());
            pb.environment().put("PGPASSWORD", dbPass);
            pb.redirectErrorStream(true);
            Process process = pb.start();
            int exitCode = process.waitFor();
            Instant done = Instant.now();
            restore.setCompletedAt(done);
            restore.setDurationMs(done.toEpochMilli() - restore.getStartedAt().toEpochMilli());
            if (exitCode != 0) {
                String err = readProcessOutput(process);
                restore.setStatus(BackupRecord.BackupStatus.FAILED);
                restore.setErrorDetail("pg_restore error: " + err);
            } else {
                restore.setStatus(BackupRecord.BackupStatus.RESTORED);
            }
            backupRepo.save(restore);
            auditService.log(actorId, "BACKUP_RESTORED", "BackupRecord", sourceBackupId, null, null);
        } catch (Exception ex) {
            log.error("Restore failed: {}", ex.getMessage(), ex);
            backupRepo.findById(restoreRecordId).ifPresent(r -> {
                r.setStatus(BackupRecord.BackupStatus.FAILED);
                r.setErrorDetail(ex.getMessage());
                backupRepo.save(r);
            });
        }
    }

    private int enforceRetentionPolicy() {
        List<BackupRecord> all = backupRepo.findAll(Sort.by("startedAt").descending());
        Instant cutoff = Instant.now().minusSeconds((long) retentionDays * 86400);
        int purged = 0;
        Set<UUID> removedIds = new HashSet<>();

        for (BackupRecord backup : all) {
            if (backup.getStartedAt() != null && backup.getStartedAt().isBefore(cutoff) && removedIds.add(backup.getBackupId())) {
                purged += deleteBackupRecord(backup, "retention policy") ? 1 : 0;
            }
        }

        if (all.size() > maxBackups) {
            for (BackupRecord backup : all.subList(maxBackups, all.size())) {
                if (removedIds.add(backup.getBackupId())) {
                    purged += deleteBackupRecord(backup, "max-backups limit") ? 1 : 0;
                }
            }
        }

        return purged;
    }

    private boolean deleteBackupRecord(BackupRecord backup, String reason) {
        try {
            deleteStoredBackupFile(backup.getStorageLocation(), reason, backup.getBackupId());
            backupRepo.delete(backup);
            return true;
        } catch (Exception ex) {
            log.warn("Could not purge backup {} for {}: {}", backup.getBackupId(), reason, ex.getMessage());
            return false;
        }
    }

    private void deleteStoredBackupFile(String storageLocation, String reason, UUID backupId) {
        if (storageLocation == null || storageLocation.isBlank() || storageLocation.startsWith("LOCAL:")) {
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(storageLocation));
        } catch (Exception ex) {
            log.warn("Could not delete backup file for {} during {}: {}", backupId, reason, ex.getMessage());
        }
    }

    private String resolveAppliedLocation() {
        try {
            List<LocationResponse> locations = locationService.getAllLocations(null, null, "ACTIVE");
            if (!locations.isEmpty()) {
                LocationResponse loc = locations.get(0);
                return String.format("%s/%s/%s/%s", safe(loc.getRegion()), safe(loc.getSubcity()), safe(loc.getWoreda()), safe(loc.getKebele()));
            }
        } catch (Exception ex) {
            log.warn("Could not resolve backup location from location API: {}", ex.getMessage());
        }
        return "LOCAL:" + backupPath;
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private String readProcessOutput(Process process) throws IOException {
        try (InputStream is = process.getInputStream()) {
            return new String(is.readAllBytes());
        }
    }

    private String sha256(Path file) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        try (InputStream is = Files.newInputStream(file);
             DigestInputStream dis = new DigestInputStream(is, md)) {
            byte[] buffer = new byte[8192];
            while (true) {
                int read = dis.read(buffer);
                if (read == -1) {
                    break;
                }
            }
        }
        byte[] hash = md.digest();
        StringBuilder sb = new StringBuilder();
        for (byte b : hash) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private String formatBytes(Long bytes) {
        if (bytes == null) return null;
        long b = bytes;
        if (b < 1024) return b + " B";
        int exp = (int) (Math.log(b) / Math.log(1024));
        char unit = "KMGTPE".charAt(exp - 1);
        return String.format("%.1f %siB", b / Math.pow(1024, exp), unit);
    }

    private String formatDurationMs(Long ms) {
        if (ms == null) return null;
        if (ms < 1000) return ms + " ms";
        long s = ms / 1000;
        if (s < 60) return s + "s";
        long m = s / 60;
        long remS = s % 60;
        if (m < 60) return String.format("%dm %ds", m, remS);
        long h = m / 60;
        long remM = m % 60;
        return String.format("%dh %dm %ds", h, remM, remS);
    }

    private BackupRecordResponse toResponse(BackupRecord b) {
        BackupRecordResponse response = BackupRecordResponse.builder()
                .backupId(b.getBackupId())
                .type(b.getType().name())
                .status(b.getStatus().name())
                .label(b.getLabel())
                .startedAt(b.getStartedAt())
                .completedAt(b.getCompletedAt())
                .durationMs(b.getDurationMs())
                .sizeBytes(b.getSizeBytes())
                .sizeDisplay(b.getSizeBytes() != null ? formatBytes(b.getSizeBytes()) : null)
                .durationDisplay(b.getDurationMs() != null ? formatDurationMs(b.getDurationMs()) : null)
                .storageLocation(b.getStorageLocation())
                .checksum(b.getChecksum())
                .errorDetail(b.getErrorDetail())
                .build();
        response.setTimestamp(b.getStartedAt());
        response.setLocation(resolveAppliedLocation());
        return response;
    }

}
