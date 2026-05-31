package com.shebaledger.fraud_detection.client;

import com.shebaledger.core.entity.Meeting;
import com.shebaledger.core.entity.MeetingAttendance;
import com.shebaledger.core.repository.MeetingAttendanceRepository;
import com.shebaledger.core.repository.MeetingRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class LocalMeetingServiceClient implements MeetingServiceClient {

    private final MeetingAttendanceRepository attendanceRepository;
    private final MeetingRepository meetingRepository;

    public LocalMeetingServiceClient(MeetingAttendanceRepository attendanceRepository,
                                     MeetingRepository meetingRepository) {
        this.attendanceRepository = attendanceRepository;
        this.meetingRepository = meetingRepository;
    }

    @Override
    public boolean isMemberPresent(UUID memberId, UUID meetingId) {
        return attendanceRepository.findByMeeting_IdAndMember_Id(meetingId, memberId)
                .map(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.PRESENT
                        || a.getStatus() == MeetingAttendance.AttendanceStatus.LATE)
                .orElse(false);
    }

    @Override
    public Optional<Boolean> verifyPresenceAtTime(UUID memberId, UUID groupId, Instant timestamp) {
        List<Meeting> activeMeetings = meetingRepository.findMeetingsActiveAtTime(groupId, timestamp);
        if (activeMeetings.isEmpty()) {
            // No meeting was open at the transaction time — cannot verify, skip check
            return Optional.empty();
        }
        Meeting meeting = activeMeetings.get(0); // most recent active meeting
        boolean present = attendanceRepository.findByMeeting_IdAndMember_Id(meeting.getId(), memberId)
                .map(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.PRESENT
                        || a.getStatus() == MeetingAttendance.AttendanceStatus.LATE)
                .orElse(false);
        return Optional.of(present);
    }
}

