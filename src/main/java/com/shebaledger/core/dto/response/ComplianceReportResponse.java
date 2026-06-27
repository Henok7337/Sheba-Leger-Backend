package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceReportResponse {
    private Instant periodFrom;
    private Instant periodTo;
    private Instant generatedAt;
    private long totalTransactions;
    private long activeGroupCount;
    private long auditLogEntries;
    private int defaultedLoanCount;
    private BigDecimal totalSavingsCollectedETB;
    private BigDecimal totalRepaymentsReceivedETB;
    private boolean nbeCompliant;
}
