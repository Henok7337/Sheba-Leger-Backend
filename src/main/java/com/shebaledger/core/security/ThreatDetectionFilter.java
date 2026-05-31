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
import org.springframework.web.util.ContentCachingRequestWrapper;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Zero-day and common web attack protection filter.
 *
 * Scans the URI, query string, headers, and request body for:
 * <ul>
 *   <li>Cross-site scripting (XSS)</li>
 *   <li>SQL injection</li>
 *   <li>Path / directory traversal</li>
 *   <li>Null-byte injection</li>
 *   <li>Command injection</li>
 *   <li>Server-side request forgery (SSRF) — private-range targets</li>
 *   <li>Known scanner / exploit-kit User-Agents</li>
 *   <li>Oversized requests (Content-Length abuse)</li>
 *   <li>HTTP response splitting</li>
 * </ul>
 *
 * Detected requests are rejected with 400, logged, and reported to
 * {@link SecurityMetricsService} which may auto-escalate to an IP block.
 */
public class ThreatDetectionFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(ThreatDetectionFilter.class);

    /** Maximum allowed request body size for inline inspection (2 MB). */
    private static final int MAX_INSPECTABLE_BODY_BYTES = 2 * 1024 * 1024;

    // ── XSS patterns ─────────────────────────────────────────────────────────
    private static final Pattern XSS = Pattern.compile(
            "(?i)(<\\s*script|javascript\\s*:|vbscript\\s*:|on\\w+\\s*=|" +
            "<\\s*iframe|<\\s*object|<\\s*embed|<\\s*form|" +
            "expression\\s*\\(|data:\\s*text/html|&#x?[0-9a-f]+;)",
            Pattern.CASE_INSENSITIVE);

    // ── SQL injection patterns ────────────────────────────────────────────────
    private static final Pattern SQLI = Pattern.compile(
            "(?i)(('\\s*(--|#|/\\*))|" +                       // comment injection
            "(\\b(OR|AND)\\b\\s+\\d+\\s*=\\s*\\d+)|" +        // tautology: OR 1=1
            "(UNION\\s+(ALL\\s+)?SELECT)|" +                   // UNION SELECT
            "(\\bINSERT\\s+INTO|\\bDROP\\s+TABLE|\\bDELETE\\s+FROM|\\bUPDATE\\s+\\w+\\s+SET)|" +
            "(EXEC(UTE)?\\s*\\(|xp_cmdshell|sp_executesql)|" + // stored procs
            "(\\bSLEEP\\s*\\(|BENCHMARK\\s*\\(|WAITFOR\\s+DELAY)|" + // time-based
            "(LOAD_FILE|INTO\\s+OUTFILE|INTO\\s+DUMPFILE))",   // file ops
            Pattern.CASE_INSENSITIVE);

    // ── Path traversal patterns ───────────────────────────────────────────────
    private static final Pattern PATH_TRAVERSAL = Pattern.compile(
            "(\\.{2}[/\\\\]|%2e%2e[%2f%5c]|%252e%252e|\\.\\.%2[fF]|%2[eE]%2[eE]/)",
            Pattern.CASE_INSENSITIVE);

    // ── Null byte injection ───────────────────────────────────────────────────
    private static final Pattern NULL_BYTE = Pattern.compile(
            "(%00|\\x00|\\u0000)",
            Pattern.CASE_INSENSITIVE);

    // ── Command injection ─────────────────────────────────────────────────────
    private static final Pattern CMD_INJECTION = Pattern.compile(
            "(?i)(;\\s*(ls|cat|wget|curl|chmod|bash|sh|nc|ncat|python|perl|ruby)|" +
            "\\|\\s*(ls|cat|wget|id|whoami|uname)|" +
            "`[^`]*`|\\$\\([^)]*\\)|" +          // backtick / $() subshell
            "/etc/passwd|/etc/shadow|/proc/self/environ)",
            Pattern.CASE_INSENSITIVE);

    // ── HTTP response splitting ───────────────────────────────────────────────
    private static final Pattern RESPONSE_SPLIT = Pattern.compile(
            "(%0[dD]|%0[aA]|\\r|\\n)",
            Pattern.CASE_INSENSITIVE);

    // ── SSRF — private/loopback IP ranges in parameter values ────────────────
    private static final Pattern SSRF = Pattern.compile(
            "(?i)(https?://(127\\.0\\.0\\.1|localhost|0\\.0\\.0\\.0|" +
            "10\\.\\d+\\.\\d+\\.\\d+|172\\.(1[6-9]|2\\d|3[01])\\.\\d+\\.\\d+|" +
            "192\\.168\\.\\d+\\.\\d+|169\\.254\\.\\d+\\.\\d+|::1))",
            Pattern.CASE_INSENSITIVE);

    // ── Known scanner / exploitation tool User-Agents ────────────────────────
    private static final List<String> MALICIOUS_AGENTS = List.of(
            "sqlmap", "nikto", "nmap", "masscan", "zgrab", "dirbuster",
            "gobuster", "wfuzz", "hydra", "metasploit", "nuclei", "acunetix",
            "nessus", "openvas", "w3af", "skipfish", "joomscan", "wpscan",
            "havij", "pangolin", "ghauri", "commix", "dalfox"
    );

    // ── Ordered list of all checks ────────────────────────────────────────────
    private record ThreatRule(String name, Pattern pattern) {}

    private static final List<ThreatRule> RULES = List.of(
            new ThreatRule("XSS",             XSS),
            new ThreatRule("SQL_INJECTION",   SQLI),
            new ThreatRule("PATH_TRAVERSAL",  PATH_TRAVERSAL),
            new ThreatRule("NULL_BYTE",       NULL_BYTE),
            new ThreatRule("CMD_INJECTION",   CMD_INJECTION),
            new ThreatRule("RESPONSE_SPLIT",  RESPONSE_SPLIT),
            new ThreatRule("SSRF",            SSRF)
    );

    // ── Endpoints excluded from body scanning (binary/file uploads) ───────────
    private static final List<String> BODY_SCAN_EXCLUSIONS = List.of(
            "/v1/profile/image", "/v1/loans/", "/v1/backup"
    );

    private final SecurityMetricsService metrics;
    private final AuditService           auditService;
    private final ObjectMapper           objectMapper;

    public ThreatDetectionFilter(SecurityMetricsService metrics,
                                  AuditService auditService,
                                  ObjectMapper objectMapper) {
        this.metrics      = metrics;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain)
            throws ServletException, IOException {

        String ip   = RateLimitingFilter.extractClientIp(request);
        String uri  = request.getRequestURI();
        String ua   = request.getHeader("User-Agent");

        // ── 1. Scanner / bot User-Agent check ────────────────────────────────
        if (ua != null) {
            String uaLower = ua.toLowerCase(Locale.ROOT);
            for (String agent : MALICIOUS_AGENTS) {
                if (uaLower.contains(agent)) {
                    block(response, ip, "SCANNER_UA", "user-agent=" + agent);
                    return;
                }
            }
        }

        // ── 2. Oversized request check (max 10 MB) ────────────────────────────
        String contentLength = request.getHeader("Content-Length");
        if (contentLength != null) {
            try {
                long len = Long.parseLong(contentLength.trim());
                if (len > 10L * 1024 * 1024) {
                    block(response, ip, "OVERSIZED_REQUEST", "size=" + len);
                    return;
                }
            } catch (NumberFormatException ignored) {}
        }

        // ── 3. Scan URI + query string ────────────────────────────────────────
        String rawUri = uri + (request.getQueryString() != null ? "?" + request.getQueryString() : "");
        String threat = detect(rawUri);
        if (threat != null) {
            block(response, ip, threat, "uri=" + uri);
            return;
        }

        // ── 4. Scan headers (only user-supplied ones likely to carry payloads) ─
        String[] suspectHeaders = {"Referer", "X-Forwarded-Host", "X-Original-URL",
                                   "X-Custom-IP-Authorization", "X-Forwarded-Server"};
        for (String h : suspectHeaders) {
            String val = request.getHeader(h);
            if (val != null) {
                threat = detect(val);
                if (threat != null) {
                    block(response, ip, threat, "header=" + h);
                    return;
                }
            }
        }

        // ── 5. Scan request parameters ────────────────────────────────────────
        Enumeration<String> paramNames = request.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String name = paramNames.nextElement();
            for (String value : request.getParameterValues(name)) {
                if (value == null) continue;
                threat = detect(value);
                if (threat == null) threat = detect(decode(value));
                if (threat != null) {
                    block(response, ip, threat, "param=" + name);
                    return;
                }
            }
        }

        // ── 6. Scan JSON/text body (skip file upload paths) ──────────────────
        if (shouldScanBody(uri, request.getContentType())) {
            ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(
                    request, MAX_INSPECTABLE_BODY_BYTES);
            chain.doFilter(wrappedRequest, response);
            // Body is available after chain.doFilter (it was consumed by the controller)
            byte[] bodyBytes = wrappedRequest.getContentAsByteArray();
            if (bodyBytes.length > 0) {
                String body = new String(bodyBytes, StandardCharsets.UTF_8);
                threat = detect(body);
                if (threat == null) threat = detect(decode(body));
                if (threat != null) {
                    // Body was already processed; log the violation but can't reject response anymore.
                    // Record for metrics/audit — future requests from this IP will be blocked.
                    metrics.recordThreatDetection(ip, threat);
                    log.warn("POST-PROCESS THREAT in body: type={} ip={} uri={}", threat, ip, uri);
                    auditThreat(ip, threat, "body uri=" + uri);
                }
            }
            return;
        }

        chain.doFilter(request, response);
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────────────────

    /** Returns the threat name if any pattern matches, otherwise null. */
    private static String detect(String input) {
        if (input == null || input.isBlank()) return null;
        for (ThreatRule rule : RULES) {
            if (rule.pattern().matcher(input).find()) {
                return rule.name();
            }
        }
        return null;
    }

    private static String decode(String value) {
        try { return URLDecoder.decode(value, StandardCharsets.UTF_8); }
        catch (Exception e) { return value; }
    }

    private boolean shouldScanBody(String uri, String contentType) {
        if (contentType == null) return false;
        String ct = contentType.toLowerCase(Locale.ROOT);
        if (!ct.contains("json") && !ct.contains("text") && !ct.contains("form")) return false;
        for (String exclusion : BODY_SCAN_EXCLUSIONS) {
            if (uri.startsWith(exclusion)) return false;
        }
        return true;
    }

    private void block(HttpServletResponse response, String ip,
                       String threatType, String detail)
            throws IOException {
        metrics.recordThreatDetection(ip, threatType);
        log.warn("THREAT BLOCKED: type={} ip={} detail={}", threatType, ip, detail);
        auditThreat(ip, threatType, detail);
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String body = objectMapper.writeValueAsString(
                ApiResponse.error("Request blocked: malicious content detected."));
        response.getWriter().write(body);
    }

    private void auditThreat(String ip, String threatType, String detail) {
        try {
            auditService.logWithContext("SYSTEM", "THREAT_DETECTION", "THREAT_DETECTED",
                    "Security", null, null, threatType + " | " + detail, ip, null, null);
        } catch (Exception ex) {
            log.debug("Could not write THREAT_DETECTED audit entry: {}", ex.getMessage());
        }
    }
}