package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record StartMeetingRequest(
        @NotNull UUID groupId,
        UUID tenantId,
        String confirmationMessage
) {
}

