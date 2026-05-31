package com.shebaledger.core.security;

import org.springframework.stereotype.Service;

/**
 * Stub metrics service retained for compatibility with SecurityService dashboard.
 * Rate limiting and threat detection have been removed from the Core Server.
 */
@Service
public class SecurityMetricsService {

    public long getRateLimitedLast24h()      { return 0; }
    public long getThreatDetectionsLast24h() { return 0; }
    public long getBlockedRequestsTotal()    { return 0; }
    public int  getActivelyBlockedIpCount()  { return 0; }
    public String getMostCommonThreatType()  { return "NONE"; }
    public long getTotalThreatDetections()   { return 0; }
}