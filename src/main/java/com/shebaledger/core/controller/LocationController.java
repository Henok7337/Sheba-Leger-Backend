package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.CreateLocationRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.LocationResponse;
import com.shebaledger.core.service.LocationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/locations")
@SecurityRequirement(name = "oauth2")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<LocationResponse>> createLocation(
            @Valid @RequestBody CreateLocationRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        LocationResponse response = locationService.createLocation(req, jwt.getSubject());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Location created successfully", response));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<LocationResponse>> updateLocation(
            @PathVariable UUID id,
            @Valid @RequestBody CreateLocationRequest req,
            @AuthenticationPrincipal Jwt jwt
    ) {
        LocationResponse response = locationService.updateLocation(id, req, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Location updated successfully", response));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteLocation(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        locationService.deleteLocation(id, jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Location deleted successfully", null));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'SECRETARY', 'TREASURER', 'MEMBER')")
    public ResponseEntity<ApiResponse<List<LocationResponse>>> getLocations(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) String region,
            @RequestParam(required = false) String status
    ) {
        List<LocationResponse> locations = locationService.getAllLocations(tenantId, region, status);
        return ResponseEntity.ok(ApiResponse.ok(locations));
    }

    @GetMapping("/tenant/{tenantId}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'SECRETARY', 'TREASURER', 'MEMBER')")
    public ResponseEntity<ApiResponse<List<LocationResponse>>> getLocationsByTenantId(
            @PathVariable UUID tenantId
    ) {
        List<LocationResponse> locations = locationService.getLocationsByTenantId(tenantId);
        return ResponseEntity.ok(ApiResponse.ok(locations));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'NGO_ADMIN', 'SECRETARY', 'TREASURER', 'MEMBER')")
    public ResponseEntity<ApiResponse<LocationResponse>> getLocationById(@PathVariable UUID id) {
        LocationResponse response = locationService.getLocationById(id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
