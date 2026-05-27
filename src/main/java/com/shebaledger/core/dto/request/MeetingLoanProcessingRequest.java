package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MeetingLoanProcessingRequest(
        @NotNull UUID id,
        @NotNull @DecimalMin("0.01") BigDecimal principal,
        Instant dueDate
) {
}

