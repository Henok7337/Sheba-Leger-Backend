package com.shebaledger.core.repository;

import com.shebaledger.core.entity.AuditLog;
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
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    Page<AuditLog>   findByActorId(String actorId, Pageable pageable);
    Page<AuditLog>   findByEntityType(String entityType, Pageable pageable);
    Page<AuditLog>   findByEntityId(UUID entityId, Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.eventTimestamp BETWEEN :from AND :to ORDER BY a.logId DESC")
    Page<AuditLog>   findByDateRange(@Param("from") Instant from,
                                     @Param("to")   Instant to,
                                     Pageable pageable);

    @Query("SELECT a FROM AuditLog a WHERE a.eventTimestamp BETWEEN :from AND :to ORDER BY a.eventTimestamp DESC")
    List<AuditLog> findAllByDateRange(@Param("from") Instant from,
                                      @Param("to") Instant to);

    Optional<AuditLog> findTopByOrderByLogIdDesc();

    long countByActionAndEventTimestampAfter(String action, Instant since);

    Page<AuditLog> findByActionIn(java.util.Collection<String> actions, Pageable pageable);

    long countByEventTimestampAfter(Instant since);

    long countByActionInAndEventTimestampAfter(java.util.Collection<String> actions, Instant since);
}
