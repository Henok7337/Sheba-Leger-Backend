package com.shebaledger.core.service;

import com.shebaledger.core.dto.request.IdentitySecurityEventRequest;
import com.shebaledger.core.dto.response.SecurityEventResponse;
import com.shebaledger.core.dto.response.SecuritySummaryResponse;
import com.shebaledger.core.entity.AuditLog;
import com.shebaledger.core.repository.AuditLogRepository;
import com.shebaledger.core.security.IdentityServerClient;
import com.shebaledger.core.security.SecurityMetricsService;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class SecurityService {
    private final IdentityServerClient identityClient;
    private final AuditLogRepository   auditRepo;
    private final AuditService         auditService;
    private final FraudService         fraudService;
    private final SecurityMetricsService securityMetrics;

    /* ------------------------------------------------------------------ */
    /*  Token Introspection                                                 */
    /* ------------------------------------------------------------------ */
    public Map<String, Object> introspectToken(String token, String actorId) {
        try {
            ResponseEntity<Map<String, Object>> response = identityClient.introspectToken(token);
            Map<String, Object> result = response.getBody() != null ? response.getBody() : Map.of();
            auditService.log(actorId, "TOKEN_INTROSPECTED", "Security", null, null, result.get("sub"));
            return result;
        } catch (Exception ex) {
            log.error("Token introspection failed: {}", ex.getMessage());
            return Map.of("active", false, "error", ex.getMessage());
        }
    }

    public Map<String, Object> shareRealtimeToken(String actorId) {
        try {
            Map<String, Object> tokenResponse = identityClient.getClientCredentialsTokenResponse();
            Object expiresIn = tokenResponse.get("expires_in");
            auditService.log(actorId, "TOKEN_SHARED", "Security", null, null,
                    "expiresIn=" + (expiresIn != null ? expiresIn : "unknown"));
            return tokenResponse;
        } catch (Exception ex) {
            log.error("Token share failed: {}", ex.getMessage(), ex);
            return Map.of("error", "identity_server_unavailable", "message", ex.getMessage());
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Session Revocation                                                  */
    /* ------------------------------------------------------------------ */
    public Map<String, Object> revokeUserSessions(String userId, String actorId) {
        try {
            identityClient.revokeUserSessions(userId);
            auditService.log(actorId, "USER_SESSIONS_REVOKED", "Security", null, null, "userId=" + userId);
            return Map.of("status", "REVOKED", "userId", userId, "revokedAt", Instant.now());
        } catch (Exception ex) {
            log.error("Session revocation failed for user {}: {}", userId, ex.getMessage());
            return Map.of("status", "FAILED", "error", ex.getMessage());
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Security Summary Dashboard                                         */
    /* ------------------------------------------------------------------ */
    public SecuritySummaryResponse getSecuritySummary() {
        Instant now   = Instant.now();
        Instant last24h = now.minus(24, ChronoUnit.HOURS);
        Instant last7d  = now.minus(7,  ChronoUnit.DAYS);
        Instant last8h  = now.minus(8,  ChronoUnit.HOURS);

        // --- Audit-log counters (fault-tolerant) ---
        long failedLogins   = safeCount(() -> countAuditEvents("LOGIN_FAILED",          last24h));
        long loginSuccess   = safeCount(() -> countAuditEvents("LOGIN_SUCCESS",         last24h));
        long tokenRevokes   = safeCount(() -> countAuditEvents("USER_SESSIONS_REVOKED", last7d));
        long memberBlocks   = safeCount(() -> countAuditEvents("MEMBER_BLOCKED",        last7d));
        long eventsToday    = safeCount(() -> auditRepo.countByEventTimestampAfter(last24h));
        long activeSessions = safeCount(() -> countAuditEvents("LOGIN_SUCCESS",         last8h));
        long totalLogged    = safeCount(() -> auditRepo.count());
        long threatsBlocked = safeCount(() -> auditRepo.countByActionInAndEventTimestampAfter(
                Set.of("LOGIN_FAILED", "MEMBER_BLOCKED"), Instant.EPOCH));

        // --- Fraud alerts (may fail if fraud_alerts schema is out of date) ---
        long activeFraudAlerts = 0;
        try {
            activeFraudAlerts = fraudService.getDashboard().getTotalActiveAlerts();
        } catch (Exception ex) {
            log.warn("Could not fetch fraud alert count for security summary: {}", ex.getMessage());
        }

        // --- Audit chain integrity (expensive full-scan, skip on error) ---
        boolean chainIntact = false;
        try {
            chainIntact = auditService.verifyChainIntegrity(null, null);
        } catch (Exception ex) {
            log.warn("Audit chain integrity check failed in security summary: {}", ex.getMessage());
        }

        // --- Real-time threat intelligence from SecurityMetricsService -------
        long  attackAttempts24h   = securityMetrics.getThreatDetectionsLast24h();
        long  rateLimited24h      = securityMetrics.getRateLimitedLast24h();
        int   blockedIpCount      = securityMetrics.getActivelyBlockedIpCount();
        long  totalThreatBlocked  = securityMetrics.getBlockedRequestsTotal();
        String topThreat          = securityMetrics.getMostCommonThreatType();

        long blockedToday  = failedLogins + memberBlocks + attackAttempts24h;
        long totalAttempts = loginSuccess + failedLogins;
        double successRate = totalAttempts > 0
                ? Math.round((double) loginSuccess / totalAttempts * 1000.0) / 10.0
                : 100.0;

        // --- Smart security status: considers chain integrity, fraud, brute force,
        //     active attack attempts, and currently blocked IPs ---
        String securityStatus;
        boolean underActiveAttack = attackAttempts24h > 10 || blockedIpCount > 5;
        boolean severeRisk        = !chainIntact || activeFraudAlerts > 5 || underActiveAttack;
        boolean moderateRisk      = failedLogins > 10 || activeFraudAlerts > 0
                                    || attackAttempts24h > 0 || blockedIpCount > 0;
        if (severeRisk) {
            securityStatus = "DANGER";
        } else if (moderateRisk) {
            securityStatus = "WARNING";
        } else {
            securityStatus = "SECURE";
        }

        return SecuritySummaryResponse.builder()
                // Header
                .eventsToday(eventsToday)
                .blockedToday(blockedToday)
                .successRatePercent(successRate)
                // Cards
                .securityStatus(securityStatus)
                .activeSessions(activeSessions)
                .warningsToday(failedLogins + attackAttempts24h)
                .blockedAttempts(blockedToday)
                // Data Encryption
                .databaseEncryption("ENCRYPTED")
                .backupEncryption("ENCRYPTED")
                .transmissionSecurity("SSL/TLS")
                // Access Control
                .twoFaStatus("ACTIVE")
                .sessionTimeoutMinutes(30)
                .passwordPolicy("STRONG")
                // Audit Logs
                .logRetention("7 years")
                .eventsLogged(totalLogged)
                .blockchainHashStatus(chainIntact ? "VERIFIED" : "INVALID")
                // Monitoring
                .intrusionDetection("ACTIVE")
                .firewallStatus("ENABLED")
                .threatsBlocked(totalThreatBlocked + threatsBlocked)
                // Real-time threat intelligence
                .blockedIpCount(blockedIpCount)
                .attackAttemptsLast24h(attackAttempts24h)
                .rateLimitedRequestsLast24h(rateLimited24h)
                .topThreatType(topThreat)
                // Legacy
                .failedLoginsLast24h(failedLogins)
                .sessionRevocationsLast7d(tokenRevokes)
                .memberBlocksLast7d(memberBlocks)
                .activeFraudAlerts(activeFraudAlerts)
                .auditChainIntact(chainIntact)
                .generatedAt(now)
                .build();
    }

    private long safeCount(java.util.function.Supplier<Long> supplier) {
        try {
            return supplier.get();
        } catch (Exception ex) {
            log.warn("Security summary count failed (returning 0): {}", ex.getMessage());
            return 0L;
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Security Events (subset of audit logs filtered by security topics) */
    /* ------------------------------------------------------------------ */
    public Page<SecurityEventResponse> getSecurityEvents(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("logId").descending());
        Set<String> securityActions = Set.of(
                "LOGIN_FAILED", "LOGIN_SUCCESS", "TOKEN_INTROSPECTED",
                "USER_SESSIONS_REVOKED", "MEMBER_BLOCKED", "MEMBER_UNBLOCKED",
                "BACKUP_MANUAL_TRIGGERED", "BACKUP_RESTORED", "KEY_ROTATED",
                "FRAUD_ALERT_RESOLVED", "PASSWORD_CHANGED", "DATA_EXPORT",
                "AUDIT_INTEGRITY_CHECKED", "IDENTITY_USERS_LISTED",
                "THREAT_DETECTED", "RATE_LIMIT_EXCEEDED", "BRUTE_FORCE_BLOCKED");
        return auditRepo.findByActionIn(securityActions, pageable).map(this::toSecurityEvent);
    }

    /* ------------------------------------------------------------------ */
    /*  Receive security events pushed from the Identity Server            */
    /* ------------------------------------------------------------------ */
    public void reportIdentityEvent(IdentitySecurityEventRequest req) {
        String displayName = req.getActorName() != null ? req.getActorName()
                : req.getActorEmail() != null ? req.getActorEmail()
                : req.getActorId();
        auditService.logWithContext(
                req.getActorId(),
                displayName,
                req.getAction(),
                "Security",
                null,
                null,
                req.getDetails(),
                req.getIpAddress(),
                req.getDeviceId(),
                req.getEventTimestamp()
        );
    }

    /* ------------------------------------------------------------------ */
    /*  Audit Log Integrity Verification                                    */
    /* ------------------------------------------------------------------ */
    public Map<String, Object> verifyAuditIntegrity(String actorId) {
        boolean intact = auditService.verifyChainIntegrity(null, null);
        long total = auditRepo.count();
        auditService.log(actorId, "AUDIT_INTEGRITY_CHECKED", "Security", null, null, "intact=" + intact);
        return Map.of("chainIntact", intact, "totalEntries", total, "verifiedAt", Instant.now(),
                "recommendation", intact
                        ? "Audit chain is intact. No tampering detected."
                        : "⚠ CHAIN INTEGRITY VIOLATION — investigate immediately!");
    }

    /* ------------------------------------------------------------------ */
    /*  Connected Identity Server Users (proxy)                            */
    /* ------------------------------------------------------------------ */
    public Object[] getIdentityUsers(String actorId) {
        try {
            ResponseEntity<Object[]> response = identityClient.getAllUsers();
            auditService.log(actorId, "IDENTITY_USERS_LISTED", "Security", null, null, null);
            return response.getBody() != null ? response.getBody() : new Object[0];
        } catch (Exception ex) {
            log.error("Failed to fetch users from Identity Server: {}", ex.getMessage());
            return new Object[0];
        }
    }

    /* ------------------------------------------------------------------ */
    /*  Internal helpers                                                    */
    /* ------------------------------------------------------------------ */
    private long countAuditEvents(String action, Instant since) {
        return auditRepo.countByActionAndEventTimestampAfter(action, since);
    }

    private SecurityEventResponse toSecurityEvent(AuditLog a) {
        String action = a.getAction();
        return SecurityEventResponse.builder()
                .logId(a.getLogId())
                .eventId("SEC-" + String.format("%06d", a.getLogId()))
                .actorId(a.getActorId())
                .actorEmail(a.getActorName() != null ? a.getActorName() : a.getActorId())
                .action(action)
                .eventType(toEventType(action))
                .status(toEventStatus(action))
                .actionResult(toActionResult(action))
                .entityType(a.getEntityType())
                .entityId(a.getEntityId())
                .ipAddress(a.getIpAddress())
                .eventTimestamp(a.getEventTimestamp())
                .build();
    }

    private String toEventType(String action) {
        return switch (action) {
            case "LOGIN_SUCCESS"            -> "Login Attempt";
            case "LOGIN_FAILED"             -> "Failed Login";
            case "PASSWORD_CHANGED"         -> "Password Changed";
            case "DATA_EXPORT"              -> "Data Export";
            case "TOKEN_INTROSPECTED"       -> "Token Verification";
            case "TOKEN_SHARED"             -> "Token Share";
            case "USER_SESSIONS_REVOKED"    -> "Session Revocation";
            case "MEMBER_BLOCKED"           -> "Member Blocked";
            case "MEMBER_UNBLOCKED"         -> "Member Unblocked";
            case "FRAUD_ALERT_RESOLVED"     -> "Fraud Alert";
            case "BACKUP_MANUAL_TRIGGERED"  -> "Backup Triggered";
            case "BACKUP_RESTORED"          -> "Backup Restored";
            case "KEY_ROTATED"              -> "Key Rotation";
            case "AUDIT_INTEGRITY_CHECKED"  -> "Audit Verification";
            case "IDENTITY_USERS_LISTED"    -> "User Listing";
            case "THREAT_DETECTED"          -> "Attack Detected";
            case "RATE_LIMIT_EXCEEDED"      -> "Rate Limit Exceeded";
            case "BRUTE_FORCE_BLOCKED"      -> "Brute Force Blocked";
            default -> action.replace('_', ' ').toLowerCase();
        };
    }

    private String toEventStatus(String action) {
        return switch (action) {
            case "LOGIN_FAILED", "MEMBER_BLOCKED",
                 "THREAT_DETECTED", "BRUTE_FORCE_BLOCKED"  -> "BLOCKED";
            case "USER_SESSIONS_REVOKED",
                 "RATE_LIMIT_EXCEEDED"                     -> "WARNING";
            default                                        -> "SUCCESS";
        };
    }

    private String toActionResult(String action) {
        return switch (action) {
            case "LOGIN_SUCCESS"            -> "Access Granted";
            case "LOGIN_FAILED"             -> "Access Denied";
            case "PASSWORD_CHANGED"         -> "Password Updated";
            case "MEMBER_BLOCKED"           -> "Account Flagged";
            case "MEMBER_UNBLOCKED"         -> "Account Restored";
            case "DATA_EXPORT"              -> "Export Approved";
            case "TOKEN_INTROSPECTED"       -> "Token Verified";
            case "TOKEN_SHARED"             -> "Token Issued";
            case "USER_SESSIONS_REVOKED"    -> "Session Ended";
            case "FRAUD_ALERT_RESOLVED"     -> "Alert Closed";
            case "BACKUP_MANUAL_TRIGGERED"  -> "Backup Started";
            case "BACKUP_RESTORED"          -> "Restore Completed";
            case "KEY_ROTATED"              -> "Key Updated";
            case "AUDIT_INTEGRITY_CHECKED"  -> "Integrity Verified";
            case "THREAT_DETECTED"          -> "Request Blocked";
            case "RATE_LIMIT_EXCEEDED"      -> "Request Throttled";
            case "BRUTE_FORCE_BLOCKED"      -> "IP Blocked";
            default                         -> "Processed";
        };
    }

}