package com.shebaledger.core.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe, in-memory security metrics hub shared by all protection filters.
 *
 * Tracks per-IP rate-limit state, brute-force counters, threat detections, and
 * aggregate dashboard values consumed by {@link com.shebaledger.core.service.SecurityService}.
 */
@Service
public class SecurityMetricsService {

    // ── Configuration constants ───────────────────────────────────────────────
    public static final int  RATE_LIMIT_REQUESTS_PER_MINUTE  = 200;
    public static final int  AUTH_RATE_LIMIT_PER_MINUTE      = 10;
    public static final int  BRUTE_FORCE_THRESHOLD           = 5;    // failed logins before block
    public static final long BRUTE_FORCE_WINDOW_SECONDS      = 900;  // 15-minute window
    public static final long IP_BLOCK_DURATION_SECONDS       = 1800; // 30-minute block

    // ── Aggregate counters (lifetime of JVM process) ──────────────────────────
    private final AtomicLong totalRateLimitedRequests = new AtomicLong(0);
    private final AtomicLong totalThreatDetections    = new AtomicLong(0);
    private final AtomicLong totalBlockedRequests     = new AtomicLong(0);

    // ── Rolling 24-h event queue for dashboard metrics ────────────────────────
    private final Deque<SecurityEvent> recentEvents = new ConcurrentLinkedDeque<>();

    // ── Per-IP state ──────────────────────────────────────────────────────────
    private final ConcurrentHashMap<String, IpState> ipStateMap = new ConcurrentHashMap<>();

    // ── Threat-type counters ──────────────────────────────────────────────────
    private final ConcurrentHashMap<String, AtomicLong> threatCounters = new ConcurrentHashMap<>();

    // ─────────────────────────────────────────────────────────────────────────
    //  Public API used by filters
    // ─────────────────────────────────────────────────────────────────────────

    /** Returns true when the IP is currently in a hard-block (brute force or manual). */
    public boolean isIpBlocked(String ip) {
        IpState state = ipStateMap.get(ip);
        if (state == null) return false;
        if (state.blockedUntil != null && Instant.now().isBefore(state.blockedUntil)) {
            return true;
        }
        if (state.blockedUntil != null) {
            state.blockedUntil = null; // expired — clear block
            state.failedLoginCount.set(0);
        }
        return false;
    }

    /**
     * Increments the per-minute request counter for this IP.
     * Returns true when the IP exceeds the general rate limit.
     */
    public boolean checkAndIncrementRateLimit(String ip, boolean isAuthEndpoint) {
        IpState state = ipStateMap.computeIfAbsent(ip, k -> new IpState());
        Instant now = Instant.now();
        synchronized (state) {
            if (state.windowStart == null || now.isAfter(state.windowStart.plusSeconds(60))) {
                state.windowStart   = now;
                state.requestCount  = 0;
                state.authCount     = 0;
            }
            state.requestCount++;
            if (isAuthEndpoint) state.authCount++;

            int limit = isAuthEndpoint ? AUTH_RATE_LIMIT_PER_MINUTE : RATE_LIMIT_REQUESTS_PER_MINUTE;
            int count = isAuthEndpoint ? state.authCount : state.requestCount;
            if (count > limit) {
                totalRateLimitedRequests.incrementAndGet();
                record(SecurityEventType.RATE_LIMITED, ip, null);
                return true;
            }
        }
        return false;
    }

    /**
     * Records a failed login for the IP. Blocks the IP when the brute-force
     * threshold is exceeded within the tracking window.
     */
    public void recordFailedLogin(String ip) {
        IpState state = ipStateMap.computeIfAbsent(ip, k -> new IpState());
        Instant now = Instant.now();
        synchronized (state) {
            if (state.loginWindowStart == null ||
                    now.isAfter(state.loginWindowStart.plusSeconds(BRUTE_FORCE_WINDOW_SECONDS))) {
                state.loginWindowStart = now;
                state.failedLoginCount.set(0);
            }
            int count = state.failedLoginCount.incrementAndGet();
            if (count >= BRUTE_FORCE_THRESHOLD) {
                state.blockedUntil = now.plusSeconds(IP_BLOCK_DURATION_SECONDS);
                totalBlockedRequests.incrementAndGet();
                record(SecurityEventType.BRUTE_FORCE_BLOCKED, ip, "ip_blocked_" + count + "_attempts");
            }
        }
    }

    /** Records a detected threat attempt (XSS, SQLi, path traversal, etc.). */
    public void recordThreatDetection(String ip, String threatType) {
        totalThreatDetections.incrementAndGet();
        totalBlockedRequests.incrementAndGet();
        threatCounters.computeIfAbsent(threatType, k -> new AtomicLong(0)).incrementAndGet();
        record(SecurityEventType.THREAT_DETECTED, ip, threatType);

        // Auto-escalate: block IP after 3 distinct threat detections in 5 minutes
        IpState state = ipStateMap.computeIfAbsent(ip, k -> new IpState());
        synchronized (state) {
            state.threatCount++;
            if (state.threatCount >= 3 && state.blockedUntil == null) {
                state.blockedUntil = Instant.now().plusSeconds(IP_BLOCK_DURATION_SECONDS);
            }
        }
    }

    // ── Dashboard-facing getters ──────────────────────────────────────────────

    public long getRateLimitedLast24h() {
        return countRecent(SecurityEventType.RATE_LIMITED);
    }

    public long getThreatDetectionsLast24h() {
        return countRecent(SecurityEventType.THREAT_DETECTED);
    }

    public long getBlockedRequestsTotal() {
        return totalBlockedRequests.get();
    }

    public int getActivelyBlockedIpCount() {
        Instant now = Instant.now();
        return (int) ipStateMap.values().stream()
                .filter(s -> s.blockedUntil != null && now.isBefore(s.blockedUntil))
                .count();
    }

    public String getMostCommonThreatType() {
        return threatCounters.entrySet().stream()
                .max(Map.Entry.comparingByValue(Comparator.comparingLong(AtomicLong::get)))
                .map(Map.Entry::getKey)
                .orElse("NONE");
    }

    public long getTotalThreatDetections() {
        return totalThreatDetections.get();
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Internal helpers
    // ─────────────────────────────────────────────────────────────────────────

    private void record(SecurityEventType type, String ip, String detail) {
        recentEvents.addLast(new SecurityEvent(type, ip, detail, Instant.now()));
        // keep the queue bounded (max 10 000 events)
        while (recentEvents.size() > 10_000) recentEvents.pollFirst();
    }

    private long countRecent(SecurityEventType type) {
        Instant cutoff = Instant.now().minus(24, ChronoUnit.HOURS);
        return recentEvents.stream()
                .filter(e -> e.type == type && e.timestamp.isAfter(cutoff))
                .count();
    }

    /** Purge expired blocks and stale IP entries every 5 minutes. */
    @Scheduled(fixedRate = 300_000)
    public void cleanup() {
        Instant now = Instant.now();
        Instant staleCutoff = now.minus(2, ChronoUnit.HOURS);
        ipStateMap.entrySet().removeIf(entry -> {
            IpState s = entry.getValue();
            boolean blockExpired  = s.blockedUntil == null || now.isAfter(s.blockedUntil);
            boolean windowExpired = s.windowStart == null  || staleCutoff.isAfter(s.windowStart);
            return blockExpired && windowExpired;
        });
        // Trim old events from the deque
        Instant eventCutoff = now.minus(25, ChronoUnit.HOURS);
        while (!recentEvents.isEmpty() && recentEvents.peekFirst().timestamp.isBefore(eventCutoff)) {
            recentEvents.pollFirst();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    //  Inner types
    // ─────────────────────────────────────────────────────────────────────────

    static class IpState {
        volatile Instant windowStart;
        volatile int     requestCount;
        volatile int     authCount;
        volatile Instant loginWindowStart;
        final    java.util.concurrent.atomic.AtomicInteger failedLoginCount = new java.util.concurrent.atomic.AtomicInteger(0);
        volatile Instant blockedUntil;
        volatile int     threatCount;
    }

    enum SecurityEventType { RATE_LIMITED, BRUTE_FORCE_BLOCKED, THREAT_DETECTED }

    record SecurityEvent(SecurityEventType type, String ip, String detail, Instant timestamp) {}
}