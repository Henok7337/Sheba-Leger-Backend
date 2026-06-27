package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackupRecordResponse {
    private UUID backupId;
    private String type;
    private String status;
    private String label;
    private String location;
    private String storageLocation;
    private String checksum;
    private String errorDetail;
    private Instant timestamp;
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    private Long sizeBytes;
    private String sizeDisplay;
    private String durationDisplay;
}
