package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.UpdateNotificationPreferencesRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.NotificationLandingResponse;
import com.shebaledger.core.dto.response.NotificationPreferencesCatalogResponse;
import com.shebaledger.core.dto.response.NotificationPreferencesResponse;
import com.shebaledger.core.service.NotificationPreferenceService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/notifications")
@SecurityRequirement(name = "oauth2")
public class NotificationController {

    private final NotificationPreferenceService preferenceService;

    public NotificationController(NotificationPreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<NotificationLandingResponse>> getLanding(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(preferenceService.getLanding(jwt.getSubject())));
    }

    @GetMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<NotificationPreferencesResponse>> getPreferences(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(ApiResponse.ok(preferenceService.getPreferences(jwt.getSubject())));
    }

    @PutMapping("/preferences")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<NotificationPreferencesResponse>> updatePreferences(
            @Valid @RequestBody UpdateNotificationPreferencesRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Notification preferences updated", preferenceService.updatePreferences(jwt.getSubject(), req)));
    }


    @GetMapping("/preferences/catalog")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<NotificationPreferencesCatalogResponse>> getPreferencesCatalog() {
        return ResponseEntity.status(HttpStatus.OK).body(ApiResponse.ok(preferenceService.catalog()));
    }
}

