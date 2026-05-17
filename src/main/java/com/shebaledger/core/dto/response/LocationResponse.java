package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LocationResponse {
    private UUID id;
    private UUID tenantId;
    private String region;
    private String subcity;
    private String woreda;
    private String kebele;
    private String status;
    private Instant createdAt;
    private Integer maximumMembers;
    private BigDecimal interestRate;
    private BigDecimal shareValue;
}
