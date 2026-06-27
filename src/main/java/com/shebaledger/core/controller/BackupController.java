package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.BackupScheduleUpdateRequest;
import com.shebaledger.core.dto.request.RestoreBackupRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.BackupRecordResponse;
import com.shebaledger.core.dto.response.BackupScheduleResponse;
import com.shebaledger.core.service.BackupService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

/**
 * Database backup lifecycle: manual backup, restore, delete, history, latest, and schedule.
 */
@RestController
@RequestMapping("/v1/backup")
@SecurityRequirement(name = "oauth2")
@RequiredArgsConstructor
class BackupController {
    private final BackupService backupService;

    /* --  Manual backup  ------------------------------------------------ */
    @PostMapping("/manual")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<BackupRecordResponse>> triggerManualBackup(@RequestParam(required = false) String label, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok("Backup initiated", backupService.triggerManualBackup(label, jwt.getSubject())));
    }

    /* --  Restore  ------------------------------------------------------ */
    @PostMapping("/{backupId}/restore")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BackupRecordResponse>> restoreBackup(@PathVariable UUID backupId, @RequestBody(required = false) RestoreBackupRequest req, @AuthenticationPrincipal Jwt jwt) {
        RestoreBackupRequest r = req != null ? req : new RestoreBackupRequest();
        return ResponseEntity.ok(ApiResponse.ok(backupService.restoreFromBackup(backupId, r, jwt.getSubject())));
    }

    /* --  Delete backup ----------------------------------------------- */
    @DeleteMapping("/{backupId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BackupRecordResponse>> deleteBackup(@PathVariable UUID backupId, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Backup deleted successfully", backupService.deleteBackup(backupId, jwt.getSubject())));
    }

    /* --  History  ------------------------------------------------------ */
    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Page<BackupRecordResponse>>> getBackupHistory(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(backupService.getBackupHistory(page, size)));
    }

    /* --  Single backup  ------------------------------------------------ */
    @GetMapping("/{backupId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<BackupRecordResponse>> getBackupById(@PathVariable UUID backupId) {
        return ResponseEntity.ok(ApiResponse.ok(backupService.getBackupById(backupId)));
    }

    /* --  Latest successful  -------------------------------------------- */
    @GetMapping("/latest")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<BackupRecordResponse>> getLatestBackup() {
        return backupService.getLatestSuccessfulBackup().map(b -> ResponseEntity.ok(ApiResponse.ok(b))).orElse(ResponseEntity.ok(ApiResponse.error("No successful backup found")));
    }

    /* --  Backup schedule ---------------------------------------------- */
    @GetMapping("/schedule")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<BackupScheduleResponse>> getBackupSchedule() {
        return ResponseEntity.ok(ApiResponse.ok(backupService.getBackupSchedule()));
    }

    @PutMapping("/schedule")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<BackupScheduleResponse>> updateBackupSchedule(@Valid @RequestBody BackupScheduleUpdateRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(backupService.updateBackupSchedule(req, jwt.getSubject())));
    }
}
