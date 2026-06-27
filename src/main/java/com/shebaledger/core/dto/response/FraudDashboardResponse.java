package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudDashboardResponse {
    private long totalActiveAlerts;
    private long alertsLast24Hours;
    private long criticalAlerts;
    private List<FraudAlertResponse> recentAlerts;
    private Instant generatedAt;
}
