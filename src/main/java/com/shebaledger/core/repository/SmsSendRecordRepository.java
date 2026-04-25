package com.shebaledger.core.repository;

import com.shebaledger.core.entity.SmsSendRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SmsSendRecordRepository extends JpaRepository<SmsSendRecord, UUID> {
    Optional<SmsSendRecord> findTopByTemplateIdOrderByStartedAtDesc(UUID templateId);

    Optional<SmsSendRecord> findTopByActorIdOrderByStartedAtDesc(String actorId);

    Page<SmsSendRecord> findAllByOrderByCreatedAtDesc(Pageable pageable);
}

