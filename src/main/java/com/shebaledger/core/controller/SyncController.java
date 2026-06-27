package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.ManualSyncRequest;
import com.shebaledger.core.dto.request.SyncPayloadRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.SyncRecordResponse;
import com.shebaledger.core.dto.response.SyncStatusResponse;
import com.shebaledger.core.service.SyncService;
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
 * Offline-first delta sync: status, manual trigger, device payload ingest, and history.
 */
@RestController
@RequestMapping("/v1/sync")
@SecurityRequirement(name = "oauth2")
@RequiredArgsConstructor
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
}
