package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.ManualSyncRequest;
import com.shebaledger.core.entity.SyncRecord;
import com.shebaledger.core.repository.SyncRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * SyncWorkerService
 * Handles background sync operations with proper transactional context.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SyncWorkerService {

    private final SyncRecordRepository syncRepo;

    @Async
    @Transactional
    public void performSync(UUID syncId, ManualSyncRequest req) {
        try {
            Thread.sleep(500); // simulate processing
            syncRepo.findById(syncId).ifPresent(r -> {
                Instant now = Instant.now();
                r.setCompletedAt(now);
                r.setDurationMs(now.toEpochMilli() - r.getStartedAt().toEpochMilli());
                r.setStatus(SyncRecord.SyncStatus.COMPLETED);
                syncRepo.save(r);
            });
        } catch (Exception ex) {
            syncRepo.findById(syncId).ifPresent(r -> {
                r.setStatus(SyncRecord.SyncStatus.FAILED);
                r.setErrorDetail(ex.getMessage());
                syncRepo.save(r);
            });
        }
    }
}