package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MeetingAttendanceRequest(
        @NotNull UUID memberId,
        @NotNull String status
) {
}

