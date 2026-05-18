package com.shebaledger.core.controller;

import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.LoanDocumentDownloadResponse;
import com.shebaledger.core.dto.response.LoanDocumentResponse;
import com.shebaledger.core.service.LoanDocumentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/v1/loans/{loanId}/documents")
@SecurityRequirement(name = "oauth2")
public class LoanAgreementController {

    private static final String DOCUMENT_MANAGER_ROLES = "hasAnyRole('SUPER_ADMIN','NGO_ADMIN','SECRETARY')";

    private final LoanDocumentService loanDocumentService;

    public LoanAgreementController(LoanDocumentService loanDocumentService) {
        this.loanDocumentService = loanDocumentService;
    }

    @GetMapping
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<List<LoanDocumentResponse>>> listLoanDocuments(@PathVariable UUID loanId) {
        return ResponseEntity.ok(ApiResponse.ok("Loan documents retrieved", loanDocumentService.listDocuments(loanId)));
    }

    @GetMapping("/agreement")
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> getAgreement(@PathVariable UUID loanId) {
        return ResponseEntity.ok(ApiResponse.ok("Loan agreement retrieved", loanDocumentService.getAgreement(loanId)));
    }

    @GetMapping("/home-plan")
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> getHomePlan(@PathVariable UUID loanId) {
        return ResponseEntity.ok(ApiResponse.ok("Home plan retrieved", loanDocumentService.getHomePlan(loanId)));
    }

    @GetMapping("/agreement/download")
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<Resource> downloadAgreement(@PathVariable UUID loanId) {
        return buildDownloadResponse(loanDocumentService.downloadAgreement(loanId));
    }

    @GetMapping("/home-plan/download")
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<Resource> downloadHomePlan(@PathVariable UUID loanId) {
        return buildDownloadResponse(loanDocumentService.downloadHomePlan(loanId));
    }

    @PostMapping(value = "/agreement", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> uploadAgreement(
            @PathVariable UUID loanId,
            @RequestPart("file") MultipartFile file
    ) {
        LoanDocumentResponse response = loanDocumentService.uploadAgreement(loanId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Loan agreement uploaded", response));
    }

    @PostMapping(value = "/home-plan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> uploadHomePlan(
            @PathVariable UUID loanId,
            @RequestPart("file") MultipartFile file
    ) {
        LoanDocumentResponse response = loanDocumentService.uploadHomePlan(loanId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Home plan uploaded", response));
    }

    @PutMapping(value = "/agreement", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> reuploadAgreement(
            @PathVariable UUID loanId,
            @RequestPart("file") MultipartFile file
    ) {
        LoanDocumentResponse response = loanDocumentService.reuploadAgreement(loanId, file);
        return ResponseEntity.ok(ApiResponse.ok("Loan agreement re-uploaded", response));
    }

    @PutMapping(value = "/home-plan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> reuploadHomePlan(
            @PathVariable UUID loanId,
            @RequestPart("file") MultipartFile file
    ) {
        LoanDocumentResponse response = loanDocumentService.reuploadHomePlan(loanId, file);
        return ResponseEntity.ok(ApiResponse.ok("Home plan re-uploaded", response));
    }

    @DeleteMapping("/agreement")
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<Void>> deleteAgreement(@PathVariable UUID loanId) {
        loanDocumentService.deleteAgreement(loanId);
        return ResponseEntity.ok(ApiResponse.ok("Loan agreement deleted", null));
    }

    @DeleteMapping("/home-plan")
    @PreAuthorize(DOCUMENT_MANAGER_ROLES)
    public ResponseEntity<ApiResponse<Void>> deleteHomePlan(@PathVariable UUID loanId) {
        loanDocumentService.deleteHomePlan(loanId);
        return ResponseEntity.ok(ApiResponse.ok("Home plan deleted", null));
    }

    private ResponseEntity<Resource> buildDownloadResponse(LoanDocumentDownloadResponse document) {
        String contentType = document.contentType() == null || document.contentType().isBlank()
                ? MediaType.APPLICATION_OCTET_STREAM_VALUE
                : document.contentType();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(document.downloadFilename(), StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .contentType(MediaType.parseMediaType(contentType))
                .body(document.resource());
    }
}
