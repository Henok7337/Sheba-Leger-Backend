package com.shebaledger.fraud_detection.client;

import com.shebaledger.core.entity.MeetingAttendance;
import com.shebaledger.core.repository.MeetingAttendanceRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class LocalMeetingServiceClient implements MeetingServiceClient {

    private final MeetingAttendanceRepository attendanceRepository;

    public LocalMeetingServiceClient(MeetingAttendanceRepository attendanceRepository) {
        this.attendanceRepository = attendanceRepository;
    }

    @Override
    public boolean isMemberPresent(UUID memberId, UUID meetingId) {
        return attendanceRepository.findByMeeting_IdAndMember_Id(meetingId, memberId)
                .map(a -> a.getStatus() == MeetingAttendance.AttendanceStatus.PRESENT
                        || a.getStatus() == MeetingAttendance.AttendanceStatus.LATE)
                .orElse(false);
    }
}

