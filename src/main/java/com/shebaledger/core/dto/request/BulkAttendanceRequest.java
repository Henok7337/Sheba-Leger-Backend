package com.shebaledger.core.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BulkAttendanceRequest(
        @NotEmpty(message = "At least one attendance entry is required")
        List<@Valid MeetingAttendanceRequest> attendances
) {}