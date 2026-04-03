package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.*;
import com.shebaledger.core.dto.response.*;
import com.shebaledger.core.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;
/* ═══════════════════════════════════════════════════════════════════════════
   SyncController
   ═══════════════════════════════════════════════════════════════════════════ */
@RestController
@RequestMapping("/v1/sync")
@SecurityRequirement(name = "oauth2")
class SyncController {
    private final SyncService syncService;

    /* --  Auto-sync status  --------------------------------------------- */
    @GetMapping("/status")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<SyncStatusResponse>> getSyncStatus(@RequestParam(required = false) UUID groupId) {
        return ResponseEntity.ok(ApiResponse.ok(syncService.getSyncStatus(groupId)));
    }

    /* --  Manual sync trigger  ------------------------------------------ */
    @PostMapping("/manual")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')")
    public ResponseEntity<ApiResponse<SyncRecordResponse>> triggerManualSync(@Valid @RequestBody ManualSyncRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.ok("Sync triggered", syncService.triggerManualSync(req, jwt.getSubject())));
    }

    /* --  Device pushes payload  ---------------------------------------- */
    @PostMapping("/ingest")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','SECRETARY','TREASURER')")
    public ResponseEntity<ApiResponse<SyncRecordResponse>> ingestPayload(@Valid @RequestBody SyncPayloadRequest payload, @RequestHeader(value = "X-Device-ID", defaultValue = "UNKNOWN") String deviceId) {
        return ResponseEntity.ok(ApiResponse.ok(syncService.ingestPayload(payload, deviceId)));
    }

    /* --  Sync history  ------------------------------------------------- */
    @GetMapping("/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Page<SyncRecordResponse>>> getSyncHistory(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(syncService.getSyncHistory(page, size)));
    }

    /* --  Single sync record  ------------------------------------------- */
    @GetMapping("/{syncId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<SyncRecordResponse>> getSyncById(@PathVariable UUID syncId) {
        return ResponseEntity.ok(ApiResponse.ok(syncService.getSyncById(syncId)));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncController(final SyncService syncService) {
        this.syncService = syncService;
    }
}
/* ═══════════════════════════════════════════════════════════════════════════
   BackupController
   ═══════════════════════════════════════════════════════════════════════════ */
@RestController
@RequestMapping("/v1/backup")
@SecurityRequirement(name = "oauth2")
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

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BackupController(final BackupService backupService) {
        this.backupService = backupService;
    }
}
/* ═══════════════════════════════════════════════════════════════════════════
   LocationController
   ═══════════════════════════════════════════════════════════════════════════ */
@RestController
@RequestMapping("/v1/locations")
@SecurityRequirement(name = "oauth2")
class LocationController {
    private final LocationService locationService;

    /* --  List all  ----------------------------------------------------- */
    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','MEMBER')")
    public ResponseEntity<ApiResponse<List<LocationResponse>>> getAllLocations(@RequestParam(required = false) String region, @RequestParam(required = false) String status) {
        return ResponseEntity.ok(ApiResponse.ok(locationService.getAllLocations(region, status)));
    }

    /* --  Get one  ------------------------------------------------------- */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY','MEMBER')")
    public ResponseEntity<ApiResponse<LocationResponse>> getLocationById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(locationService.getLocationById(id)));
    }

    /* --  Create  -------------------------------------------------------- */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<LocationResponse>> createLocation(@Valid @RequestBody CreateLocationRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location created", locationService.createLocation(req, jwt.getSubject())));
    }

    /* --  Update  -------------------------------------------------------- */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<LocationResponse>> updateLocation(@PathVariable UUID id, @Valid @RequestBody CreateLocationRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(locationService.updateLocation(id, req, jwt.getSubject())));
    }

    /* --  Delete  -------------------------------------------------------- */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteLocation(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        locationService.deleteLocation(id, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Location deleted", null));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LocationController(final LocationService locationService) {
        this.locationService = locationService;
    }
}
