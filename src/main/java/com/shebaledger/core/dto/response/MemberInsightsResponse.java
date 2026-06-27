package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberInsightsResponse {
    private int totalMembers;
    private double averageConsistencyScore;
    private List<MemberStat> members;
    private Instant generatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberStat {
        private UUID memberId;
        private String fullName;
        private String phoneNumber;
        private String status;
        private int consistencyScore;
        private int activeLoans;
        private BigDecimal totalSavings;
        private BigDecimal totalShares;
        private int creditScore;
        private String riskLevel;
        private double attendanceRate;
        private double repaymentRate;
        private double savingsFactor;
    }
}
