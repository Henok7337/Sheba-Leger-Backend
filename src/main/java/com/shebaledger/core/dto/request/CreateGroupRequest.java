package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateGroupRequest {

    @NotNull(message = "Tenant ID is required")
    private UUID tenantId;

    @NotNull(message = "Location ID is required")
    private UUID locationId;

    private String groupName;
    private BigDecimal shareValue;
    private BigDecimal interestRate;
}