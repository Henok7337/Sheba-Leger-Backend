package com.shebaledger.core.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BulkContributionRequest(
        @NotEmpty(message = "At least one contribution is required")
        List<@Valid MeetingContributionRequest> contributions
) {}