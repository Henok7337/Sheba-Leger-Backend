package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllReportsSummaryResponse {
    private long totalGroups;
    private long activeGroups;
    private long totalLoans;
    private long overdueLoans;
    private BigDecimal totalCapitalETB;
    private Instant generatedAt;
}
