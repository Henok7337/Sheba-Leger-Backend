package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record MeetingLoanProcessRequest(
        @NotNull UUID memberId,
        @NotNull @DecimalMin("1.00") BigDecimal principal,
        Instant dueDate
) {
}

