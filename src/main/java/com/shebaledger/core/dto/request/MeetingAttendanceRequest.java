package com.shebaledger.core.dto.request;

import com.shebaledger.core.entity.MeetingAttendance;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MeetingAttendanceRequest(
        @NotNull UUID id,
        @NotNull MeetingAttendance.AttendanceStatus status
) {
}

