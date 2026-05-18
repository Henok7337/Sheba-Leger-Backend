package com.shebaledger.core.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record LedgerSummaryResponse(
        long totalGroups,
        long activeGroups,
        BigDecimal totalCapitalETB,
        BigDecimal outstandingLoansETB,
        long totalDefaulters,
        Instant generatedAt
) {
}