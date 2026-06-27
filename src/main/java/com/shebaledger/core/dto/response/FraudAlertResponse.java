package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudAlertResponse {
    private UUID alertId;
    private UUID memberId;
    private UUID groupId;
    private String severity;
    private String alertType;
    private String description;
    private String memberName;
    private String resolvedBy;
    private String resolutionNote;
    private boolean isActive;
    private Instant resolvedAt;
    private Instant createdAt;
}
