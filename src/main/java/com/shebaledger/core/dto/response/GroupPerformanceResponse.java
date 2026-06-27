package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupPerformanceResponse {
    private UUID groupId;
    private String groupName;
    private String status;
    private String locationName;
    private BigDecimal totalCapital;
    private BigDecimal outstandingLoanBalance;
    private BigDecimal shareValue;
    private BigDecimal interestRate;
    private long memberCount;
    private long activeLoans;
    private double averageConsistencyScore;
    private double averageLoanRiskScore;
}
