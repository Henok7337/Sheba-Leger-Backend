package com.shebaledger.core.dto.request;

import com.shebaledger.core.entity.MeetingAttendance;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MeetingAttendanceRequest(
        @NotBlank String identityUserId,
        @NotNull MeetingAttendance.AttendanceStatus status
) {
}

