package com.shebaledger.core.dto.response;

import java.math.BigDecimal;

public record RegionalDistributionResponse(
        String region,
        long groupCount,
        BigDecimal totalCapital,
        BigDecimal totalCapitalPercentage
) {
}