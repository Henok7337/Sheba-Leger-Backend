package com.shebaledger.core.repository;

import com.shebaledger.core.entity.MeetingAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MeetingAttendanceRepository extends JpaRepository<MeetingAttendance, UUID> {
    Optional<MeetingAttendance> findByMeeting_IdAndMember_Id(UUID meetingId, UUID memberId);

    List<MeetingAttendance> findByMeeting_Id(UUID meetingId);
}

