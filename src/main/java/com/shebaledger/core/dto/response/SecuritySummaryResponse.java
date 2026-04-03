package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;

public class SecuritySummaryResponse {
    private long failedLoginsLast24h;
    private long sessionRevocationsLast7d;
    private long memberBlocksLast7d;
    private long activeFraudAlerts;
    private boolean auditChainIntact;
    private Instant generatedAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SecuritySummaryResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long failedLoginsLast24h;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long sessionRevocationsLast7d;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long memberBlocksLast7d;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long activeFraudAlerts;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean auditChainIntact;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant generatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SecuritySummaryResponseBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse.SecuritySummaryResponseBuilder failedLoginsLast24h(final long failedLoginsLast24h) {
            this.failedLoginsLast24h = failedLoginsLast24h;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse.SecuritySummaryResponseBuilder sessionRevocationsLast7d(final long sessionRevocationsLast7d) {
            this.sessionRevocationsLast7d = sessionRevocationsLast7d;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse.SecuritySummaryResponseBuilder memberBlocksLast7d(final long memberBlocksLast7d) {
            this.memberBlocksLast7d = memberBlocksLast7d;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse.SecuritySummaryResponseBuilder activeFraudAlerts(final long activeFraudAlerts) {
            this.activeFraudAlerts = activeFraudAlerts;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse.SecuritySummaryResponseBuilder auditChainIntact(final boolean auditChainIntact) {
            this.auditChainIntact = auditChainIntact;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse.SecuritySummaryResponseBuilder generatedAt(final Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecuritySummaryResponse build() {
            return new SecuritySummaryResponse(this.failedLoginsLast24h, this.sessionRevocationsLast7d, this.memberBlocksLast7d, this.activeFraudAlerts, this.auditChainIntact, this.generatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SecuritySummaryResponse.SecuritySummaryResponseBuilder(failedLoginsLast24h=" + this.failedLoginsLast24h + ", sessionRevocationsLast7d=" + this.sessionRevocationsLast7d + ", memberBlocksLast7d=" + this.memberBlocksLast7d + ", activeFraudAlerts=" + this.activeFraudAlerts + ", auditChainIntact=" + this.auditChainIntact + ", generatedAt=" + this.generatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SecuritySummaryResponse.SecuritySummaryResponseBuilder builder() {
        return new SecuritySummaryResponse.SecuritySummaryResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getFailedLoginsLast24h() {
        return this.failedLoginsLast24h;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getSessionRevocationsLast7d() {
        return this.sessionRevocationsLast7d;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getMemberBlocksLast7d() {
        return this.memberBlocksLast7d;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getActiveFraudAlerts() {
        return this.activeFraudAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean isAuditChainIntact() {
        return this.auditChainIntact;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getGeneratedAt() {
        return this.generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setFailedLoginsLast24h(final long failedLoginsLast24h) {
        this.failedLoginsLast24h = failedLoginsLast24h;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSessionRevocationsLast7d(final long sessionRevocationsLast7d) {
        this.sessionRevocationsLast7d = sessionRevocationsLast7d;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMemberBlocksLast7d(final long memberBlocksLast7d) {
        this.memberBlocksLast7d = memberBlocksLast7d;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActiveFraudAlerts(final long activeFraudAlerts) {
        this.activeFraudAlerts = activeFraudAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAuditChainIntact(final boolean auditChainIntact) {
        this.auditChainIntact = auditChainIntact;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGeneratedAt(final Instant generatedAt) {
        this.generatedAt = generatedAt;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof SecuritySummaryResponse)) return false;
        final SecuritySummaryResponse other = (SecuritySummaryResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getFailedLoginsLast24h() != other.getFailedLoginsLast24h()) return false;
        if (this.getSessionRevocationsLast7d() != other.getSessionRevocationsLast7d()) return false;
        if (this.getMemberBlocksLast7d() != other.getMemberBlocksLast7d()) return false;
        if (this.getActiveFraudAlerts() != other.getActiveFraudAlerts()) return false;
        if (this.isAuditChainIntact() != other.isAuditChainIntact()) return false;
        final java.lang.Object this$generatedAt = this.getGeneratedAt();
        final java.lang.Object other$generatedAt = other.getGeneratedAt();
        if (this$generatedAt == null ? other$generatedAt != null : !this$generatedAt.equals(other$generatedAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof SecuritySummaryResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $failedLoginsLast24h = this.getFailedLoginsLast24h();
        result = result * PRIME + (int) ($failedLoginsLast24h >>> 32 ^ $failedLoginsLast24h);
        final long $sessionRevocationsLast7d = this.getSessionRevocationsLast7d();
        result = result * PRIME + (int) ($sessionRevocationsLast7d >>> 32 ^ $sessionRevocationsLast7d);
        final long $memberBlocksLast7d = this.getMemberBlocksLast7d();
        result = result * PRIME + (int) ($memberBlocksLast7d >>> 32 ^ $memberBlocksLast7d);
        final long $activeFraudAlerts = this.getActiveFraudAlerts();
        result = result * PRIME + (int) ($activeFraudAlerts >>> 32 ^ $activeFraudAlerts);
        result = result * PRIME + (this.isAuditChainIntact() ? 79 : 97);
        final java.lang.Object $generatedAt = this.getGeneratedAt();
        result = result * PRIME + ($generatedAt == null ? 43 : $generatedAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "SecuritySummaryResponse(failedLoginsLast24h=" + this.getFailedLoginsLast24h() + ", sessionRevocationsLast7d=" + this.getSessionRevocationsLast7d() + ", memberBlocksLast7d=" + this.getMemberBlocksLast7d() + ", activeFraudAlerts=" + this.getActiveFraudAlerts() + ", auditChainIntact=" + this.isAuditChainIntact() + ", generatedAt=" + this.getGeneratedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SecuritySummaryResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SecuritySummaryResponse(final long failedLoginsLast24h, final long sessionRevocationsLast7d, final long memberBlocksLast7d, final long activeFraudAlerts, final boolean auditChainIntact, final Instant generatedAt) {
        this.failedLoginsLast24h = failedLoginsLast24h;
        this.sessionRevocationsLast7d = sessionRevocationsLast7d;
        this.memberBlocksLast7d = memberBlocksLast7d;
        this.activeFraudAlerts = activeFraudAlerts;
        this.auditChainIntact = auditChainIntact;
        this.generatedAt = generatedAt;
    }
}
