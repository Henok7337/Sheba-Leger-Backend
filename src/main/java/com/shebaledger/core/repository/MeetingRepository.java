package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MeetingRepository extends JpaRepository<Meeting, UUID> {
    List<Meeting> findByGroup_IdOrderByStartedAtDesc(UUID groupId);
    List<Meeting> findByStatusOrderByStartedAtDesc(Meeting.MeetingStatus status);
    List<Meeting> findByGroup_IdAndStatusOrderByStartedAtDesc(UUID groupId, Meeting.MeetingStatus status);

    @Query("SELECT m FROM Meeting m WHERE m.scheduledAt >= :start AND m.scheduledAt <= :end")
    List<Meeting> findScheduledBetween(@Param("start") Instant start, @Param("end") Instant end);

    List<Meeting> findAllByOrderByStartedAtDesc();

    @Query("SELECT m FROM Meeting m WHERE m.group.id = :groupId " +
           "AND m.startedAt <= :timestamp " +
           "AND (m.status = 'OPEN' OR (m.closedAt IS NOT NULL AND m.closedAt >= :timestamp)) " +
           "ORDER BY m.startedAt DESC")
    List<Meeting> findMeetingsActiveAtTime(@Param("groupId") UUID groupId, @Param("timestamp") Instant timestamp);
}

