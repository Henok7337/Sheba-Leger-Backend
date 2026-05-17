package com.shebaledger.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BackupScheduleResponse {
    private String fullBackupTime;
    private String incrementalBackupInterval;
    private Integer retentionDays;
    private Integer maxBackups;
    private String scheduleStatus;
    private List<String> notes;
}

