package com.shebaledger.core.dto.request;

import lombok.Getter;
import lombok.Setter;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@Getter
@Setter
public class BackupScheduleUpdateRequest {
    @Size(max = 128)
    private String fullBackupTime;

    @Size(max = 128)
    private String incrementalBackupInterval;

    @Min(0)
    private Integer retentionDays;

    @Min(1)
    private Integer maxBackups;
}

