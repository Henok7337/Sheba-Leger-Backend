package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;

public record EditMeetingRequest(
        @NotBlank String confirmationMessage
) {
}

