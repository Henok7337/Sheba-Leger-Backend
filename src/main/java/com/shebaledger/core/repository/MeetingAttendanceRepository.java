package com.shebaledger.core.repository;

import com.shebaledger.core.entity.MeetingAttendance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingAttendanceRepository extends JpaRepository<MeetingAttendance, UUID> {
    Optional<MeetingAttendance> findByMeeting_IdAndMember_Id(UUID meetingId, UUID memberId);
    List<MeetingAttendance> findByMeeting_Id(UUID meetingId);
    long countByMeeting_Id(UUID meetingId);
    boolean existsByMember_IdAndMeeting_IdAndStatus(UUID memberId, UUID meetingId, MeetingAttendance.AttendanceStatus status);
}

