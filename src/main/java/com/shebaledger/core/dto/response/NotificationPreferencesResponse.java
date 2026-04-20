package com.shebaledger.core.dto.response;

import java.time.Instant;
import java.util.UUID;

public record NotificationPreferencesResponse(
        UUID id,
        UUID memberId,
        boolean emailNotifications,
        boolean smsNotifications,
        boolean fraudAlerts,
        boolean weeklySummaryReports,
        Instant createdAt,
        Instant updatedAt
) {
}

