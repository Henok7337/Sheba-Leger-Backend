package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.IdentitySecurityEventRequest;
import com.shebaledger.core.dto.request.IntrospectTokenRequest;
import com.shebaledger.core.dto.request.RevokeSessionRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.AuditLogResponse;
import com.shebaledger.core.dto.response.SecurityEventResponse;
import com.shebaledger.core.dto.response.SecuritySummaryResponse;
import com.shebaledger.core.service.AuditService;
import com.shebaledger.core.service.SecurityService;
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
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Security Hub REST API — bridges the Core Server ↔ Identity Server (token
 * introspection/share, session revocation), the immutable audit log + integrity
 * verification, and Identity-Server security-event ingestion.
 */
@RestController
@RequestMapping("/v1/security")
@SecurityRequirement(name = "oauth2")
@RequiredArgsConstructor
class SecurityController {
    private final SecurityService securityService;
    private final AuditService auditService;

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<SecuritySummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok(securityService.getSecuritySummary()));
    }

    @GetMapping("/events")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Page<SecurityEventResponse>>> getSecurityEvents(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(securityService.getSecurityEvents(page, size)));
    }

    @PostMapping("/token/introspect")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> introspectToken(@Valid @RequestBody IntrospectTokenRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(securityService.introspectToken(req.getToken(), jwt.getSubject())));
    }

    @PostMapping("/token/share")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> shareToken(@AuthenticationPrincipal Jwt jwt) {
        Map<String, Object> token = securityService.shareRealtimeToken(jwt.getSubject());
        Object accessToken = token.get("access_token");
        if (accessToken instanceof String accessTokenValue && !accessTokenValue.isBlank()) {
            return ResponseEntity.ok(ApiResponse.ok("Real-time token fetched", token));
        }
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.error("Identity Server unavailable for token share"));
    }

    @PostMapping("/sessions/revoke")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> revokeSession(@Valid @RequestBody RevokeSessionRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(securityService.revokeUserSessions(req.getUserId(), jwt.getSubject())));
    }

    /* ── Audit Log ───────────────────────────────────────────────────── */
    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getAuditLogs(@RequestParam(required = false) String actorId, @RequestParam(required = false) String entityType, @RequestParam(required = false) UUID entityId, @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.ok(auditService.getLogs(actorId, entityType, entityId, from, to, page, size)));
    }

    @GetMapping("/audit-logs/integrity")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verifyIntegrity(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(securityService.verifyAuditIntegrity(jwt.getSubject())));
    }

    /* ── Identity Server proxy ───────────────────────────────────────── */
    @GetMapping("/identity/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Object[]>> getIdentityUsers(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(securityService.getIdentityUsers(jwt.getSubject())));
    }

    /* ── Identity Server event ingestion ────────────────────────────── */
    /**
     * Called by the Identity Server (M2M / service account) to push login and
     * other security events into the Core Server's immutable audit log.
     * The Identity Server must authenticate with a token that has SUPER_ADMIN
     * or an equivalent service-account role.
     */
    @PostMapping("/events/report")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> reportIdentityEvent(
            @Valid @RequestBody IdentitySecurityEventRequest req) {
        securityService.reportIdentityEvent(req);
        return ResponseEntity.ok(ApiResponse.ok("Security event recorded", null));
    }
}
