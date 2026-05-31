package com.shebaledger.core.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shebaledger.core.dto.response.ApiResponse;
import com.shebaledger.core.service.AuditService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Per-IP rate limiting and brute-force protection filter.
 *
 * <ul>
 *   <li>General endpoints: {@value SecurityMetricsService#RATE_LIMIT_REQUESTS_PER_MINUTE} req/min per IP</li>
 *   <li>Auth endpoint ({@code /v1/auth/token}): {@value SecurityMetricsService#AUTH_RATE_LIMIT_PER_MINUTE} req/min per IP</li>
 *   <li>Brute force: IP blocked for 30 minutes after
 *       {@value SecurityMetricsService#BRUTE_FORCE_THRESHOLD} failed logins in 15 minutes</li>
 * </ul>
 *
 * Failed login detection works by inspecting the HTTP response status code after
 * the filter chain executes — a 401 on the auth endpoint counts as one failed attempt.
 */
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);

    private static final String AUTH_PATH   = "/v1/auth/token";
    private static final String REPORT_PATH = "/v1/security/events/report";

    private final SecurityMetricsService metrics;
    private final AuditService           auditService;
    private final ObjectMapper           objectMapper;

    public RateLimitingFilter(SecurityMetricsService metrics,
                              AuditService auditService,
                              ObjectMapper objectMapper) {
        this.metrics       = metrics;
        this.auditService  = auditService;
        this.objectMapper  = objectMapper;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain)
            throws ServletException, IOException {

        String ip           = extractClientIp(request);
        String path         = request.getRequestURI();
        boolean isAuthPath  = path.endsWith(AUTH_PATH);

        // 1. Hard-block check (brute force or auto-escalated from threat detection)
        if (metrics.isIpBlocked(ip)) {
            log.warn("BLOCKED IP attempted request: ip={} path={}", ip, path);
            reject(response, HttpStatus.FORBIDDEN,
                   "Your IP address has been temporarily blocked due to suspicious activity.");
            return;
        }

        // 2. Rate limit check
        if (metrics.checkAndIncrementRateLimit(ip, isAuthPath)) {
            log.warn("RATE LIMITED: ip={} path={}", ip, path);
            response.setHeader("Retry-After", "60");
            reject(response, HttpStatus.TOO_MANY_REQUESTS,
                   "Too many requests. Please slow down and try again in a minute.");
            return;
        }

        // 3. Proceed through the filter chain; track failed login attempts afterwards
        chain.doFilter(request, response);

        if (isAuthPath && response.getStatus() == HttpStatus.UNAUTHORIZED.value()) {
            metrics.recordFailedLogin(ip);
            log.debug("Failed login recorded: ip={}", ip);
            // Persist to audit log asynchronously via existing service (best-effort)
            try {
                auditService.log("SYSTEM", "LOGIN_FAILED", "Security", null, null,
                        "ip=" + ip);
            } catch (Exception ex) {
                log.debug("Could not write LOGIN_FAILED audit entry: {}", ex.getMessage());
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Prefers {@code X-Forwarded-For} so reverse-proxy deployments see the real client IP. */
    static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            // take the first (leftmost) IP — the original client
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) return realIp.trim();
        return request.getRemoteAddr();
    }

    private void reject(HttpServletResponse response, HttpStatus status, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String body = objectMapper.writeValueAsString(ApiResponse.error(message));
        response.getWriter().write(body);
    }
}