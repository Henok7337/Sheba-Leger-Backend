package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Create a location by tenantId. Region, subcity, woreda, kebele, maxMembers, interestRate, and shareValue are fetched from the Identity Server using the tenant record.")
public class CreateLocationRequest {

    @NotNull(message = "Tenant ID is required")
    @Schema(description = "Tenant identifier used to fetch location details from the Identity Server", example = "91bc20ea-4f77-4abc-a4d0-eeb30f481b3")
    private UUID tenantId;

    @Schema(description = "Optional location status; defaults to ACTIVE when omitted", example = "ACTIVE")
    private String status;
}