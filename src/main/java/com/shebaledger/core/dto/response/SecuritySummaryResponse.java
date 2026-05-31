package com.shebaledger.core.dto.response;

import java.time.Instant;

public class SecuritySummaryResponse {

    // ── Header stats ──────────────────────────────────────────────────────────
    private long eventsToday;
    private long blockedToday;
    private double successRatePercent;

    // ── Summary cards ─────────────────────────────────────────────────────────
    private String securityStatus;       // SECURE / WARNING / DANGER
    private long activeSessions;
    private long warningsToday;
    private long blockedAttempts;

    // ── Data Encryption ───────────────────────────────────────────────────────
    private String databaseEncryption;   // ENCRYPTED
    private String backupEncryption;     // ENCRYPTED
    private String transmissionSecurity; // SSL/TLS

    // ── Access Control ────────────────────────────────────────────────────────
    private String twoFaStatus;          // ACTIVE
    private int sessionTimeoutMinutes;   // 30
    private String passwordPolicy;       // STRONG

    // ── Audit Logs ────────────────────────────────────────────────────────────
    private String logRetention;         // 7 years
    private long eventsLogged;
    private String blockchainHashStatus; // VERIFIED / INVALID

    // ── Monitoring ────────────────────────────────────────────────────────────
    private String intrusionDetection;         // ACTIVE
    private String firewallStatus;             // ENABLED
    private long threatsBlocked;

    // ── Real-time threat intelligence ─────────────────────────────────────────
    private int  blockedIpCount;               // IPs currently in hard-block
    private long attackAttemptsLast24h;        // XSS / SQLi / traversal detections
    private long rateLimitedRequestsLast24h;   // requests throttled by rate limiter
    private String topThreatType;              // most frequent attack vector detected

    // ── Legacy / backward-compatible fields ───────────────────────────────────
    private long failedLoginsLast24h;
    private long sessionRevocationsLast7d;
    private long memberBlocksLast7d;
    private long activeFraudAlerts;
    private boolean auditChainIntact;
    private Instant generatedAt;

    public SecuritySummaryResponse() {}

    private SecuritySummaryResponse(Builder b) {
        this.eventsToday = b.eventsToday;
        this.blockedToday = b.blockedToday;
        this.successRatePercent = b.successRatePercent;
        this.securityStatus = b.securityStatus;
        this.activeSessions = b.activeSessions;
        this.warningsToday = b.warningsToday;
        this.blockedAttempts = b.blockedAttempts;
        this.databaseEncryption = b.databaseEncryption;
        this.backupEncryption = b.backupEncryption;
        this.transmissionSecurity = b.transmissionSecurity;
        this.twoFaStatus = b.twoFaStatus;
        this.sessionTimeoutMinutes = b.sessionTimeoutMinutes;
        this.passwordPolicy = b.passwordPolicy;
        this.logRetention = b.logRetention;
        this.eventsLogged = b.eventsLogged;
        this.blockchainHashStatus = b.blockchainHashStatus;
        this.intrusionDetection = b.intrusionDetection;
        this.firewallStatus = b.firewallStatus;
        this.threatsBlocked = b.threatsBlocked;
        this.blockedIpCount = b.blockedIpCount;
        this.attackAttemptsLast24h = b.attackAttemptsLast24h;
        this.rateLimitedRequestsLast24h = b.rateLimitedRequestsLast24h;
        this.topThreatType = b.topThreatType;
        this.failedLoginsLast24h = b.failedLoginsLast24h;
        this.sessionRevocationsLast7d = b.sessionRevocationsLast7d;
        this.memberBlocksLast7d = b.memberBlocksLast7d;
        this.activeFraudAlerts = b.activeFraudAlerts;
        this.auditChainIntact = b.auditChainIntact;
        this.generatedAt = b.generatedAt;
    }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private long eventsToday;
        private long blockedToday;
        private double successRatePercent;
        private String securityStatus;
        private long activeSessions;
        private long warningsToday;
        private long blockedAttempts;
        private String databaseEncryption;
        private String backupEncryption;
        private String transmissionSecurity;
        private String twoFaStatus;
        private int sessionTimeoutMinutes;
        private String passwordPolicy;
        private String logRetention;
        private long eventsLogged;
        private String blockchainHashStatus;
        private String intrusionDetection;
        private String firewallStatus;
        private long threatsBlocked;
        private int  blockedIpCount;
        private long attackAttemptsLast24h;
        private long rateLimitedRequestsLast24h;
        private String topThreatType;
        private long failedLoginsLast24h;
        private long sessionRevocationsLast7d;
        private long memberBlocksLast7d;
        private long activeFraudAlerts;
        private boolean auditChainIntact;
        private Instant generatedAt;

        public Builder eventsToday(long v)              { this.eventsToday = v; return this; }
        public Builder blockedToday(long v)             { this.blockedToday = v; return this; }
        public Builder successRatePercent(double v)     { this.successRatePercent = v; return this; }
        public Builder securityStatus(String v)         { this.securityStatus = v; return this; }
        public Builder activeSessions(long v)           { this.activeSessions = v; return this; }
        public Builder warningsToday(long v)            { this.warningsToday = v; return this; }
        public Builder blockedAttempts(long v)          { this.blockedAttempts = v; return this; }
        public Builder databaseEncryption(String v)     { this.databaseEncryption = v; return this; }
        public Builder backupEncryption(String v)       { this.backupEncryption = v; return this; }
        public Builder transmissionSecurity(String v)   { this.transmissionSecurity = v; return this; }
        public Builder twoFaStatus(String v)            { this.twoFaStatus = v; return this; }
        public Builder sessionTimeoutMinutes(int v)     { this.sessionTimeoutMinutes = v; return this; }
        public Builder passwordPolicy(String v)         { this.passwordPolicy = v; return this; }
        public Builder logRetention(String v)           { this.logRetention = v; return this; }
        public Builder eventsLogged(long v)             { this.eventsLogged = v; return this; }
        public Builder blockchainHashStatus(String v)   { this.blockchainHashStatus = v; return this; }
        public Builder intrusionDetection(String v)            { this.intrusionDetection = v; return this; }
        public Builder firewallStatus(String v)                { this.firewallStatus = v; return this; }
        public Builder threatsBlocked(long v)                  { this.threatsBlocked = v; return this; }
        public Builder blockedIpCount(int v)                   { this.blockedIpCount = v; return this; }
        public Builder attackAttemptsLast24h(long v)           { this.attackAttemptsLast24h = v; return this; }
        public Builder rateLimitedRequestsLast24h(long v)      { this.rateLimitedRequestsLast24h = v; return this; }
        public Builder topThreatType(String v)                 { this.topThreatType = v; return this; }
        public Builder failedLoginsLast24h(long v)             { this.failedLoginsLast24h = v; return this; }
        public Builder sessionRevocationsLast7d(long v) { this.sessionRevocationsLast7d = v; return this; }
        public Builder memberBlocksLast7d(long v)       { this.memberBlocksLast7d = v; return this; }
        public Builder activeFraudAlerts(long v)        { this.activeFraudAlerts = v; return this; }
        public Builder auditChainIntact(boolean v)      { this.auditChainIntact = v; return this; }
        public Builder generatedAt(Instant v)           { this.generatedAt = v; return this; }
        public SecuritySummaryResponse build()          { return new SecuritySummaryResponse(this); }
    }

    // ── Getters ───────────────────────────────────────────────────────────────
    public long getEventsToday()              { return eventsToday; }
    public long getBlockedToday()             { return blockedToday; }
    public double getSuccessRatePercent()     { return successRatePercent; }
    public String getSecurityStatus()         { return securityStatus; }
    public long getActiveSessions()           { return activeSessions; }
    public long getWarningsToday()            { return warningsToday; }
    public long getBlockedAttempts()          { return blockedAttempts; }
    public String getDatabaseEncryption()     { return databaseEncryption; }
    public String getBackupEncryption()       { return backupEncryption; }
    public String getTransmissionSecurity()   { return transmissionSecurity; }
    public String getTwoFaStatus()            { return twoFaStatus; }
    public int getSessionTimeoutMinutes()     { return sessionTimeoutMinutes; }
    public String getPasswordPolicy()         { return passwordPolicy; }
    public String getLogRetention()           { return logRetention; }
    public long getEventsLogged()             { return eventsLogged; }
    public String getBlockchainHashStatus()   { return blockchainHashStatus; }
    public String getIntrusionDetection()           { return intrusionDetection; }
    public String getFirewallStatus()               { return firewallStatus; }
    public long getThreatsBlocked()                 { return threatsBlocked; }
    public int  getBlockedIpCount()                 { return blockedIpCount; }
    public long getAttackAttemptsLast24h()          { return attackAttemptsLast24h; }
    public long getRateLimitedRequestsLast24h()     { return rateLimitedRequestsLast24h; }
    public String getTopThreatType()                { return topThreatType; }
    public long getFailedLoginsLast24h()            { return failedLoginsLast24h; }
    public long getSessionRevocationsLast7d() { return sessionRevocationsLast7d; }
    public long getMemberBlocksLast7d()       { return memberBlocksLast7d; }
    public long getActiveFraudAlerts()        { return activeFraudAlerts; }
    public boolean isAuditChainIntact()       { return auditChainIntact; }
    public Instant getGeneratedAt()           { return generatedAt; }

    // ── Setters ───────────────────────────────────────────────────────────────
    public void setEventsToday(long v)              { this.eventsToday = v; }
    public void setBlockedToday(long v)             { this.blockedToday = v; }
    public void setSuccessRatePercent(double v)     { this.successRatePercent = v; }
    public void setSecurityStatus(String v)         { this.securityStatus = v; }
    public void setActiveSessions(long v)           { this.activeSessions = v; }
    public void setWarningsToday(long v)            { this.warningsToday = v; }
    public void setBlockedAttempts(long v)          { this.blockedAttempts = v; }
    public void setDatabaseEncryption(String v)     { this.databaseEncryption = v; }
    public void setBackupEncryption(String v)       { this.backupEncryption = v; }
    public void setTransmissionSecurity(String v)   { this.transmissionSecurity = v; }
    public void setTwoFaStatus(String v)            { this.twoFaStatus = v; }
    public void setSessionTimeoutMinutes(int v)     { this.sessionTimeoutMinutes = v; }
    public void setPasswordPolicy(String v)         { this.passwordPolicy = v; }
    public void setLogRetention(String v)           { this.logRetention = v; }
    public void setEventsLogged(long v)             { this.eventsLogged = v; }
    public void setBlockchainHashStatus(String v)   { this.blockchainHashStatus = v; }
    public void setIntrusionDetection(String v)          { this.intrusionDetection = v; }
    public void setFirewallStatus(String v)              { this.firewallStatus = v; }
    public void setThreatsBlocked(long v)                { this.threatsBlocked = v; }
    public void setBlockedIpCount(int v)                 { this.blockedIpCount = v; }
    public void setAttackAttemptsLast24h(long v)         { this.attackAttemptsLast24h = v; }
    public void setRateLimitedRequestsLast24h(long v)    { this.rateLimitedRequestsLast24h = v; }
    public void setTopThreatType(String v)               { this.topThreatType = v; }
    public void setFailedLoginsLast24h(long v)           { this.failedLoginsLast24h = v; }
    public void setSessionRevocationsLast7d(long v) { this.sessionRevocationsLast7d = v; }
    public void setMemberBlocksLast7d(long v)       { this.memberBlocksLast7d = v; }
    public void setActiveFraudAlerts(long v)        { this.activeFraudAlerts = v; }
    public void setAuditChainIntact(boolean v)      { this.auditChainIntact = v; }
    public void setGeneratedAt(Instant v)           { this.generatedAt = v; }
}