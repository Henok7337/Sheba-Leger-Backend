package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.*;
import com.shebaledger.core.dto.response.*;
import com.shebaledger.core.entity.UssdMenu;
import com.shebaledger.core.service.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.*;
@RestController
@RequestMapping("/v1/communication")
@SecurityRequirement(name = "oauth2")
class CommunicationController {
    private final CommunicationService communicationService;
    private final NotificationPreferenceService notificationPreferenceService;

    /* ── SMS ─────────────────────────────────────────────────────────── */
    @PostMapping("/sms/send")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> sendSms(@Valid @RequestBody SendSmsRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.sendSms(req, jwt.getSubject())));
    }

    @GetMapping("/sms/inbox")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsInboxResponse>> getSmsInbox(@RequestParam(required = false, defaultValue = "0") String lastReceivedId) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.fetchInboxMessages(lastReceivedId)));
    }

    @GetMapping("/sms/history")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Page<SmsSendRecordResponse>>> getSmsHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.getSmsHistory(page, size)));
    }

    @DeleteMapping("/sms/history/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteSmsHistory(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        communicationService.deleteSmsHistory(id, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping("/sms/broadcast/{groupId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> broadcastToGroup(@PathVariable UUID groupId, @RequestParam UUID templateId, @RequestBody(required = false) Map<String, String> variables, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.broadcastToGroup(groupId, templateId, variables, jwt.getSubject())));
    }

    /* ── SMS Templates ───────────────────────────────────────────────── */
    @GetMapping("/sms/templates")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<List<SmsTemplateResponse>>> getTemplates() {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.getAllTemplates()));
    }

    @GetMapping("/sms/templates/active")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<List<SmsTemplateResponse>>> getActiveTemplates() {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.getActiveTemplates()));
    }

    @GetMapping("/sms/templates/active/{type}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsTemplateResponse>> getActiveTemplateByType(@PathVariable String type) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.getActiveTemplateByType(type)));
    }

    @GetMapping("/sms/templates/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsTemplateResponse>> getTemplateById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.getTemplateById(id)));
    }

    @PostMapping("/sms/templates")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsTemplateResponse>> createTemplate(@Valid @RequestBody CreateSmsTemplateRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Template created", communicationService.createTemplate(req, jwt.getSubject())));
    }

    @PutMapping("/sms/templates/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsTemplateResponse>> updateTemplate(@PathVariable UUID id, @Valid @RequestBody CreateSmsTemplateRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.updateTemplate(id, req, jwt.getSubject())));
    }

    @PatchMapping("/sms/templates/{id}/activate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsTemplateResponse>> activateTemplate(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Template activated", communicationService.activateTemplate(id, jwt.getSubject())));
    }

    @PatchMapping("/sms/templates/{id}/deactivate")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<SmsTemplateResponse>> deactivateTemplate(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok("Template deactivated", communicationService.deactivateTemplate(id, jwt.getSubject())));
    }

    @DeleteMapping("/sms/templates/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteTemplate(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        communicationService.deleteTemplate(id, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Template deleted", null));
    }

    @PutMapping("/sms/templates/master-notifications")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<NotificationPreferencesResponse>> updateSmsMasterNotifications(
            @Valid @RequestBody UpdateSmsMasterNotificationRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                "SMS notifications updated",
                notificationPreferenceService.updateSmsMasterPreference(jwt.getSubject(), req.smsNotificationsEnabled())
        ));
    }

    /* ── USSD ────────────────────────────────────────────────────────── */
    @PostMapping(value = "/ussd/callback", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<String> ussdCallback(@ModelAttribute UssdResponseRequest req) {
        String response = communicationService.handleUssdCallback(req);
        return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN).body(response);
    }

    @GetMapping("/ussd/menus")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<List<UssdMenuResponse>>> getUssdMenus() {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.getUssdMenus()));
    }

    @PostMapping("/ussd/menus")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<UssdMenuResponse>> createMenu(@RequestBody UssdMenu menu, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Menu created", communicationService.createUssdMenu(menu, jwt.getSubject())));
    }

    @PutMapping("/ussd/menus/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<ApiResponse<UssdMenuResponse>> updateMenu(@PathVariable UUID id, @RequestBody UssdMenu menu, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(communicationService.updateUssdMenu(id, menu, jwt.getSubject())));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CommunicationController(final CommunicationService communicationService, final NotificationPreferenceService notificationPreferenceService) {
        this.communicationService = communicationService;
        this.notificationPreferenceService = notificationPreferenceService;
    }
}
@RestController
@RequestMapping("/v1/fraud")
@SecurityRequirement(name = "oauth2")
class FraudController {
    private final FraudService fraudService;

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<FraudDashboardResponse>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.getDashboard()));
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<Page<FraudAlertResponse>>> getAlerts(@RequestParam(required = false) UUID groupId, @RequestParam(required = false) String severity, @RequestParam(required = false) Boolean active, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.getAlerts(groupId, severity, active, page, size)));
    }

    @GetMapping("/alerts/{alertId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','AUDITOR')")
    public ResponseEntity<ApiResponse<FraudAlertResponse>> getAlertById(@PathVariable UUID alertId) {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.getAlertById(alertId)));
    }

    @PatchMapping("/alerts/{alertId}/resolve")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<FraudAlertResponse>> resolveAlert(@PathVariable UUID alertId, @Valid @RequestBody ResolveAlertRequest req, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(fraudService.resolveAlert(alertId, req.getResolutionNote(), jwt.getSubject())));
    }

    @PatchMapping("/members/{memberId}/block")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> blockMember(@PathVariable UUID memberId, @RequestParam(defaultValue = "Manual block by admin") String reason, @AuthenticationPrincipal Jwt jwt) {
        fraudService.blockAccount(memberId, reason, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Member blocked", null));
    }

    @PatchMapping("/members/{memberId}/unblock")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> unblockMember(@PathVariable UUID memberId, @AuthenticationPrincipal Jwt jwt) {
        fraudService.unblockAccount(memberId, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Member unblocked", null));
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudController(final FraudService fraudService) {
        this.fraudService = fraudService;
    }
}

//   SecurityController  — bridges Core Server ↔ Identity Server

@RestController
@RequestMapping("/v1/security")
@SecurityRequirement(name = "oauth2")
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
        if (accessToken instanceof String && !((String) accessToken).isBlank()) {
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

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SecurityController(final SecurityService securityService, final AuditService auditService) {
        this.securityService = securityService;
        this.auditService = auditService;
    }
}
