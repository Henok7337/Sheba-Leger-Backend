package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SyncStatusResponse {
    private Instant lastSyncAt;
    private String lastSyncStatus;
    private long pendingRecords;
    private boolean autoSyncEnabled;
}
