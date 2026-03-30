package com.shebaledger.core.repository;

import com.shebaledger.core.entity.BackupRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BackupRecordRepository extends JpaRepository<BackupRecord, UUID> {
    List<BackupRecord> findByType(BackupRecord.BackupType type);
    List<BackupRecord> findByStatus(BackupRecord.BackupStatus status);

    @Query("SELECT b FROM BackupRecord b ORDER BY b.startedAt DESC")
    Page<BackupRecord> findRecentBackups(Pageable pageable);

    Optional<BackupRecord> findTopByStatusOrderByStartedAtDesc(BackupRecord.BackupStatus status);
}
