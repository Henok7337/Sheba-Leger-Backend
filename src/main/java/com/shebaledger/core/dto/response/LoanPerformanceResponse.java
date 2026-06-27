package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanPerformanceResponse {
    private long totalLoans;
    private long activeLoans;
    private long paidLoans;
    private long overdueLoans;
    private long defaultedLoans;
    private BigDecimal totalDisbursedETB;
    private BigDecimal totalRepaidETB;
    private BigDecimal outstandingBalanceETB;
    private double repaymentRatePct;
    private double defaultRatePct;
    private Instant generatedAt;
}
