package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;

public record CloseMeetingRequest(
        @NotNull Boolean confirmClose,
        String closeNote
) {
}

