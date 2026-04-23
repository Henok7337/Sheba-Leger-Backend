package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateNotificationPreferencesRequest(
        @NotNull Boolean emailNotifications,
        @NotNull Boolean smsNotifications,
        @NotNull Boolean fraudAlerts,
        @NotNull Boolean weeklySummaryReports
) {
}

