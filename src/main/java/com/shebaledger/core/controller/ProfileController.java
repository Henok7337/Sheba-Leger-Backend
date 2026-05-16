package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.ProfileImageResponse;
import com.shebaledger.core.service.ProfileImageService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v1/profile")
@SecurityRequirement(name = "oauth2")
public class ProfileController {

    private final ProfileImageService profileImageService;

    public ProfileController(ProfileImageService profileImageService) {
        this.profileImageService = profileImageService;
    }

    @GetMapping("/image")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ProfileImageResponse>> getProfileImage(@AuthenticationPrincipal Jwt jwt) {
        ProfileImageResponse response = profileImageService.getProfileImage(jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Profile image retrieved", response));
    }

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ProfileImageResponse>> uploadProfileImage(
            @RequestPart("image") MultipartFile image,
            @AuthenticationPrincipal Jwt jwt
    ) {
        ProfileImageResponse response = profileImageService.uploadProfileImage(jwt.getSubject(), image);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Profile image uploaded", response));
    }

    @DeleteMapping("/image")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Void>> deleteProfileImage(@AuthenticationPrincipal Jwt jwt) {
        profileImageService.deleteProfileImage(jwt.getSubject());
        return ResponseEntity.ok(ApiResponse.ok("Profile image deleted", null));
    }
}

