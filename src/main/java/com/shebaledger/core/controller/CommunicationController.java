package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.*;
import com.shebaledger.core.dto.response.*;
import com.shebaledger.core.entity.UssdMenu;
import com.shebaledger.core.service.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * Communication Hub REST API: SMS send/inbox/history/broadcast, SMS templates,
 * and the USSD callback + menu management.
 */
@RestController
@RequestMapping("/v1/communication")
@SecurityRequirement(name = "oauth2")
@RequiredArgsConstructor
class CommunicationController {
    private final CommunicationService communicationService;
    private final NotificationPreferenceService notificationPreferenceService;

    /* ── SMS ─────────────────────────────────────────────────────────── */
    @PostMapping("/sms/send")
    @PreAuthorize("isAuthenticated()")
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
}
