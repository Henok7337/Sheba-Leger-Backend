package com.shebaledger.core.dto.response;

import java.util.List;

public record NotificationPreferencesCatalogResponse(
        String title,
        String subtitle,
        List<NotificationPreferenceOption> options
) {
    public record NotificationPreferenceOption(
            String key,
            String label,
            String description
    ) {
    }
}

