package com.shebaledger.core.controller;

import com.shebaledger.core.service.ScoringDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Internal M2M endpoints consumed exclusively by the Identity Server's
 * credit scoring engine. All requests must carry the header:
 *   X-Identity-Service: sheba-ledger-identity
 *
 * These endpoints are NOT intended for web clients or NGO admins.
 */
@Slf4j
@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class ScoringDataController {

    private static final String IDENTITY_SERVICE_HEADER = "X-Identity-Service";
    private static final String EXPECTED_CALLER         = "sheba-ledger-identity";

    private final ScoringDataService scoringDataService;

    // ── Single-member factor endpoints ─────────────────────────────────────

    @GetMapping("/savings/summary")
    public ResponseEntity<ScoringDataService.ScoringFactorResponse> getSavingsFactor(
            @RequestParam("userId") String userId,
            HttpServletRequest request) {
        requireInternalCaller(request);
        return ResponseEntity.ok(scoringDataService.getSavingsFactor(userId));
    }

    @GetMapping("/loans/repayment-rate")
    public ResponseEntity<ScoringDataService.ScoringFactorResponse> getRepaymentRate(
            @RequestParam("userId") String userId,
            HttpServletRequest request) {
        requireInternalCaller(request);
        return ResponseEntity.ok(scoringDataService.getRepaymentRate(userId));
    }

    @GetMapping("/attendance/rate")
    public ResponseEntity<ScoringDataService.ScoringFactorResponse> getAttendanceRate(
            @RequestParam("userId") String userId,
            HttpServletRequest request) {
        requireInternalCaller(request);
        return ResponseEntity.ok(scoringDataService.getAttendanceRate(userId));
    }

    // ── Batch endpoint ─────────────────────────────────────────────────────

    @PostMapping("/scoring/factors")
    public ResponseEntity<Map<String, ScoringDataService.ScoringFactors>> getBatchFactors(
            @RequestBody BatchScoringRequest request,
            HttpServletRequest httpRequest) {
        requireInternalCaller(httpRequest);
        if (request.userIds() == null || request.userIds().isEmpty()) {
            return ResponseEntity.ok(Map.of());
        }
        return ResponseEntity.ok(scoringDataService.getBatchScoringFactors(request.userIds()));
    }

    // ── Consistency score sync ─────────────────────────────────────────────

    @PostMapping("/members/{identityUserId}/consistency-score")
    public ResponseEntity<Void> updateConsistencyScore(
            @PathVariable String identityUserId,
            @RequestBody ConsistencyScoreUpdate body,
            HttpServletRequest request) {
        requireInternalCaller(request);
        scoringDataService.updateConsistencyScore(identityUserId, body.score());
        return ResponseEntity.noContent().build();
    }

    // ── Guard ──────────────────────────────────────────────────────────────

    private void requireInternalCaller(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_SUPER_ADMIN".equals(a.getAuthority()))) {
            return;
        }
        String caller = request.getHeader(IDENTITY_SERVICE_HEADER);
        if (!EXPECTED_CALLER.equals(caller)) {
            log.warn("Rejected scoring-data request: missing or wrong {} header (got: {})",
                    IDENTITY_SERVICE_HEADER, caller);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This endpoint is restricted to internal service calls");
        }
    }

    // ── Request/response records ───────────────────────────────────────────

    public record BatchScoringRequest(List<String> userIds) {}

    public record ConsistencyScoreUpdate(int score) {}
}
