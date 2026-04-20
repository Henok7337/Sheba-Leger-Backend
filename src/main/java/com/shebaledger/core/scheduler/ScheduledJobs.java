package com.shebaledger.core.scheduler;

import com.shebaledger.core.service.BackupService;
import com.shebaledger.core.service.SyncService;
import com.shebaledger.core.service.fraud.BenfordAnalysisService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Scheduled jobs for automatic backup and synchronisation.
 *
 * <p>These jobs run in the background independently of any user request.
 * They can be disabled per-environment via {@code application.yml}:
 * <pre>
 *   backup.schedule.auto-enabled: false
 *   sync.auto.enabled: false
 * </pre>
 */
@Component
public class ScheduledJobs {
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ScheduledJobs.class);
    private final BackupService backupService;
    private final SyncService syncService;
    private final BenfordAnalysisService benfordAnalysisService;

    /* ------------------------------------------------------------------ */
    /*  Automatic daily backup — 02:00 UTC                                 */
    /* ------------------------------------------------------------------ */
    @Scheduled(cron = "${backup.schedule.cron:0 0 2 * * *}")
    @ConditionalOnProperty(name = "backup.schedule.auto-enabled", havingValue = "true", matchIfMissing = true)
    public void runScheduledBackup() {
        log.info("=== [SCHEDULER] Daily backup job starting ===");
        try {
            backupService.runAutoBackup();
        } catch (Exception ex) {
            log.error("[SCHEDULER] Daily backup failed: {}", ex.getMessage(), ex);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Automatic sync — every 15 minutes                                  */
    /* ------------------------------------------------------------------ */
    @Scheduled(cron = "${sync.auto.cron:0 */15 * * * *}")
    @ConditionalOnProperty(name = "sync.auto.enabled", havingValue = "true", matchIfMissing = true)
    public void runScheduledSync() {
        log.debug("[SCHEDULER] Auto-sync job starting");
        try {
            syncService.runAutoSync();
        } catch (Exception ex) {
            log.error("[SCHEDULER] Auto-sync failed: {}", ex.getMessage(), ex);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Overdue loan check — every day at 06:00 UTC                        */
    /* ------------------------------------------------------------------ */
    @Scheduled(cron = "0 0 6 * * *")
    public void checkOverdueLoans() {
        log.info("[SCHEDULER] Checking for overdue loans");
        // Intentionally left as a hook — loan service can be injected here
        // to update statuses and trigger SMS reminders via CommunicationService.
    }

    /* ------------------------------------------------------------------ */
    /*  Nightly Benford's Law analysis — once per night at 05:00 UTC       */
    /* ------------------------------------------------------------------ */
    @Scheduled(cron = "0 0 5 * * *")
    @ConditionalOnProperty(name = "fraud.benford.nightly-enabled", havingValue = "true", matchIfMissing = true)
    public void runNightlyBenfordAnalysis() {
        log.info("[SCHEDULER] Running nightly Benford's Law fraud analysis");
        try {
            benfordAnalysisService.runNightlyBenfordAnalysis();
        } catch (Exception ex) {
            log.error("[SCHEDULER] Benford analysis failed: {}", ex.getMessage(), ex);
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ScheduledJobs(final BackupService backupService, final SyncService syncService, final BenfordAnalysisService benfordAnalysisService) {
        this.backupService = backupService;
        this.syncService = syncService;
        this.benfordAnalysisService = benfordAnalysisService;
    }
}
