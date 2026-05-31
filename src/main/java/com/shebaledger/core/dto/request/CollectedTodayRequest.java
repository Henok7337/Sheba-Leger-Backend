package com.shebaledger.core.dto.request;

import java.time.LocalDate;

public record CollectedTodayRequest(
        LocalDate date
) {
}