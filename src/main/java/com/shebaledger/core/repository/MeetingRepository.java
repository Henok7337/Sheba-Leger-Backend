package com.shebaledger.core.repository;

import com.shebaledger.core.entity.Meeting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MeetingRepository extends JpaRepository<Meeting, UUID> {
    List<Meeting> findByGroup_IdOrderByStartedAtDesc(UUID groupId);
    List<Meeting> findByStatusOrderByStartedAtDesc(Meeting.MeetingStatus status);
    List<Meeting> findByGroup_IdAndStatusOrderByStartedAtDesc(UUID groupId, Meeting.MeetingStatus status);
}

