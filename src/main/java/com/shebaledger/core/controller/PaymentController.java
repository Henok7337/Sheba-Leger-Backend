package com.shebaledger.core.controller;

import com.shebaledger.core.dto.request.InitializeDepositRequest;
import com.shebaledger.core.dto.request.LoanDisbursementRequest;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.dto.response.PaymentInitResponse;
import com.shebaledger.core.service.PaymentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * Chapa-backed payment endpoints.
 *  - POST /v1/payments/initialize         : member starts a deposit (cash-in), returns a checkout URL.
 *  - GET  /v1/payments/verify/{txRef}     : manual verification / settlement fallback.
 *  - POST /v1/payments/loans/{id}/disburse: treasurer disburses an approved loan (cash-out).
 *
 * The async webhook ({@code /v1/integration/chapa/webhook}) remains the primary settlement path.
 */
@RestController
@RequestMapping("/v1/payments")
@RequiredArgsConstructor
@SecurityRequirement(name = "oauth2")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initialize")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<PaymentInitResponse>> initialize(
            @Valid @RequestBody InitializeDepositRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        PaymentInitResponse response = paymentService.initializeDeposit(resolveIdentityUserId(jwt), request);
        return ResponseEntity.ok(ApiResponse.ok("Deposit initialized", response));
    }

    @GetMapping("/verify/{txRef}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<Map<String, Object>>> verify(@PathVariable String txRef) {
        boolean verified = paymentService.verify(txRef);
        return ResponseEntity.ok(ApiResponse.ok(
                verified ? "Payment verified" : "Payment not verified",
                Map.of("txRef", txRef, "verified", verified)));
    }

    @PostMapping("/loans/{loanId}/disburse")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','NGO_ADMIN','TREASURER')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> disburseLoan(
            @PathVariable UUID loanId,
            @Valid @RequestBody LoanDisbursementRequest request) {
        boolean queued = paymentService.disburseLoan(loanId, request);
        return ResponseEntity.ok(ApiResponse.ok(
                queued ? "Disbursement queued" : "Disbursement failed",
                Map.of("loanId", loanId.toString(), "queued", queued)));
    }

    /**
     * Identity tokens carry the Identity user id in the {@code userId} claim ({@code sub} is the
     * phone number); members are linked to that id on the Core. Falls back to the subject.
     */
    private String resolveIdentityUserId(Jwt jwt) {
        for (String claim : new String[]{"userId", "user_id"}) {
            String value = jwt.getClaimAsString(claim);
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return jwt.getSubject();
    }
}
