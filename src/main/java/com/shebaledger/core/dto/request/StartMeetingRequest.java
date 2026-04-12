package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record StartMeetingRequest(
        @NotNull UUID groupId,
        Instant scheduledAt,
        @NotNull Boolean confirmStart,
        UUID secretaryMemberId,
        UUID chairpersonMemberId,
        UUID treasurerMemberId
) {
}

