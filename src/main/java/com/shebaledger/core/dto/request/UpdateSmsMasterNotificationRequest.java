package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;

public record UpdateSmsMasterNotificationRequest(
        @NotNull Boolean smsNotificationsEnabled
) {
}

