package com.shebaledger.core.repository;

import com.shebaledger.core.entity.MeetingAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingAttendanceRepository extends JpaRepository<MeetingAttendance, UUID> {
    Optional<MeetingAttendance> findByMeeting_IdAndMember_Id(UUID meetingId, UUID memberId);
    List<MeetingAttendance> findByMeeting_Id(UUID meetingId);
    long countByMeeting_Id(UUID meetingId);
    boolean existsByMember_IdAndMeeting_IdAndStatus(UUID memberId, UUID meetingId, MeetingAttendance.AttendanceStatus status);

    @Query("SELECT COUNT(a) FROM MeetingAttendance a WHERE a.member.id = :memberId AND a.status IN ('PRESENT','LATE')")
    long countAttendedByMember(@Param("memberId") UUID memberId);

    @Query("SELECT COUNT(m) FROM Meeting m WHERE m.group.id = :groupId AND m.status = 'CLOSED'")
    long countClosedMeetingsByGroup(@Param("groupId") UUID groupId);
}

