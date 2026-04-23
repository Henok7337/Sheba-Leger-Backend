package com.shebaledger.core.dto.response;

public record NotificationLandingResponse(
        NotificationPreferencesResponse preferences,
        NotificationPreferencesCatalogResponse catalog
) {
}

