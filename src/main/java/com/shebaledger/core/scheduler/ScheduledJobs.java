package com.shebaledger.core.scheduler;

import com.shebaledger.core.repository.VSLAGroupRepository;
import com.shebaledger.core.service.BackupService;
import com.shebaledger.core.service.GraphAnalysisService;
import com.shebaledger.core.service.SyncService;
import com.shebaledger.fraud_detection.service.BenfordAnalysisService;
import com.shebaledger.core.service.CommunicationService;
import com.shebaledger.core.service.XGBoostModelService;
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
    private final CommunicationService communicationService;
    private final XGBoostModelService xgBoostModelService;
    private final GraphAnalysisService graphAnalysisService;
    private final VSLAGroupRepository groupRepository;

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
    /*  Incremental backup — every 12 hours                                */
    /* ------------------------------------------------------------------ */
    @Scheduled(cron = "${backup.schedule.incremental-cron:0 0 */12 * * *}")
    @ConditionalOnProperty(name = "backup.schedule.auto-enabled", havingValue = "true", matchIfMissing = true)
    public void runScheduledIncrementalBackup() {
        log.info("=== [SCHEDULER] Incremental backup job starting ===");
        try {
            backupService.runIncrementalBackup();
        } catch (Exception ex) {
            log.error("[SCHEDULER] Incremental backup failed: {}", ex.getMessage(), ex);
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
        log.info("[SCHEDULER] Checking for overdue loans and upcoming reminders");
        try {
            communicationService.sendMeetingReminders();
            communicationService.sendRepaymentReminders();
        } catch (Exception ex) {
            log.error("[SCHEDULER] Automated reminders failed: {}", ex.getMessage());
        }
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

    // Retraining is now data-driven: FraudFeedbackService triggers performPeriodicRetraining()
    // automatically once MIN_SAMPLES_PER_CLASS verified examples accumulate in both classes.
    // This scheduled job is kept as an optional safety fallback but is disabled by default.
    @Scheduled(cron = "0 30 3 * * *")
    @ConditionalOnProperty(name = "fraud.model.periodic-training-enabled", havingValue = "true", matchIfMissing = false)
    public void runPeriodicModelRetraining() {
        log.info("[SCHEDULER] Running fallback periodic XGBoost model retraining");
        try {
            xgBoostModelService.performPeriodicRetraining();
        } catch (Exception ex) {
            log.error("[SCHEDULER] Periodic model retraining failed: {}", ex.getMessage(), ex);
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Nightly collusion & tampering analysis — 05:30 UTC                 */
    /* ------------------------------------------------------------------ */
    @Scheduled(cron = "0 30 5 * * *")
    @ConditionalOnProperty(name = "fraud.collusion.nightly-enabled", havingValue = "true", matchIfMissing = true)
    public void runNightlyCollusionAnalysis() {
        log.info("[SCHEDULER] Running nightly collusion and tampering analysis");
        try {
            groupRepository.findAll().forEach(group ->
                graphAnalysisService.performCollusionAndTamperingAnalysis(group.getId()));
        } catch (Exception ex) {
            log.error("[SCHEDULER] Collusion analysis failed: {}", ex.getMessage(), ex);
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ScheduledJobs(
            final BackupService backupService,
            final SyncService syncService,
            final BenfordAnalysisService benfordAnalysisService,
            final CommunicationService communicationService,
            final XGBoostModelService xgBoostModelService,
            final GraphAnalysisService graphAnalysisService,
            final VSLAGroupRepository groupRepository) {
        this.backupService = backupService;
        this.syncService = syncService;
        this.benfordAnalysisService = benfordAnalysisService;
        this.communicationService = communicationService;
        this.xgBoostModelService = xgBoostModelService;
        this.graphAnalysisService = graphAnalysisService;
        this.groupRepository = groupRepository;
    }
}

