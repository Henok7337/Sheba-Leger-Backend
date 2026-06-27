package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {
    private Long logId;
    private String actorId;
    private String actorName;
    private String action;
    private String entityType;
    private String preValue;
    private String postValue;
    private String checksum;
    private String ipAddress;
    private UUID entityId;
    private Instant eventTimestamp;
}
