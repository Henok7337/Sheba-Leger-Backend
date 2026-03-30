package com.shebaledger.core.repository;

import com.shebaledger.core.entity.SyncRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SyncRecordRepository extends JpaRepository<SyncRecord, UUID> {
    List<SyncRecord> findByStatus(SyncRecord.SyncStatus status);
    List<SyncRecord> findByVslaGroup_Id(UUID groupId);

    @Query("SELECT s FROM SyncRecord s ORDER BY s.startedAt DESC")
    Page<SyncRecord> findRecentSyncs(Pageable pageable);

    @Query("SELECT s FROM SyncRecord s WHERE s.startedAt BETWEEN :from AND :to")
    List<SyncRecord> findByDateRange(@Param("from") Instant from, @Param("to") Instant to);

    Optional<SyncRecord> findTopByVslaGroup_IdOrderByStartedAtDesc(UUID groupId);
}
