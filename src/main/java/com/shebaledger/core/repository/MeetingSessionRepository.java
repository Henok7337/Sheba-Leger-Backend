package com.shebaledger.core.repository;

import com.shebaledger.core.entity.MeetingSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingSessionRepository extends JpaRepository<MeetingSession, UUID> {
    Optional<MeetingSession> findFirstByGroup_IdAndStatusOrderByStartedAtDesc(UUID groupId, MeetingSession.MeetingStatus status);
}

