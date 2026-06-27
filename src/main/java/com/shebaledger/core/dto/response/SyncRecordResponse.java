package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncRecordResponse {
    private UUID syncId;
    private UUID groupId;
    private String triggerType;
    private String status;
    private String groupName;
    private String initiatorDevice;
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    private Integer recordsSent;
    private Integer recordsReceived;
    private Integer conflictsDetected;
    private Integer errorsEncountered;
}
