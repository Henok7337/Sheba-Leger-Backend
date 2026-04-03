package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.List;

public class FraudDashboardResponse {
    private long totalActiveAlerts;
    private long alertsLast24Hours;
    private long criticalAlerts;
    private List<FraudAlertResponse> recentAlerts;
    private Instant generatedAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class FraudDashboardResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long totalActiveAlerts;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long alertsLast24Hours;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long criticalAlerts;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private List<FraudAlertResponse> recentAlerts;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant generatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        FraudDashboardResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudDashboardResponse.FraudDashboardResponseBuilder totalActiveAlerts(final long totalActiveAlerts) {
            this.totalActiveAlerts = totalActiveAlerts;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudDashboardResponse.FraudDashboardResponseBuilder alertsLast24Hours(final long alertsLast24Hours) {
            this.alertsLast24Hours = alertsLast24Hours;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudDashboardResponse.FraudDashboardResponseBuilder criticalAlerts(final long criticalAlerts) {
            this.criticalAlerts = criticalAlerts;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudDashboardResponse.FraudDashboardResponseBuilder recentAlerts(final List<FraudAlertResponse> recentAlerts) {
            this.recentAlerts = recentAlerts;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudDashboardResponse.FraudDashboardResponseBuilder generatedAt(final Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudDashboardResponse build() {
            return new FraudDashboardResponse(this.totalActiveAlerts, this.alertsLast24Hours, this.criticalAlerts, this.recentAlerts, this.generatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "FraudDashboardResponse.FraudDashboardResponseBuilder(totalActiveAlerts=" + this.totalActiveAlerts + ", alertsLast24Hours=" + this.alertsLast24Hours + ", criticalAlerts=" + this.criticalAlerts + ", recentAlerts=" + this.recentAlerts + ", generatedAt=" + this.generatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static FraudDashboardResponse.FraudDashboardResponseBuilder builder() {
        return new FraudDashboardResponse.FraudDashboardResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getTotalActiveAlerts() {
        return this.totalActiveAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getAlertsLast24Hours() {
        return this.alertsLast24Hours;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getCriticalAlerts() {
        return this.criticalAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public List<FraudAlertResponse> getRecentAlerts() {
        return this.recentAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getGeneratedAt() {
        return this.generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalActiveAlerts(final long totalActiveAlerts) {
        this.totalActiveAlerts = totalActiveAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAlertsLast24Hours(final long alertsLast24Hours) {
        this.alertsLast24Hours = alertsLast24Hours;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCriticalAlerts(final long criticalAlerts) {
        this.criticalAlerts = criticalAlerts;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRecentAlerts(final List<FraudAlertResponse> recentAlerts) {
        this.recentAlerts = recentAlerts;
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
        if (!(o instanceof FraudDashboardResponse)) return false;
        final FraudDashboardResponse other = (FraudDashboardResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getTotalActiveAlerts() != other.getTotalActiveAlerts()) return false;
        if (this.getAlertsLast24Hours() != other.getAlertsLast24Hours()) return false;
        if (this.getCriticalAlerts() != other.getCriticalAlerts()) return false;
        final java.lang.Object this$recentAlerts = this.getRecentAlerts();
        final java.lang.Object other$recentAlerts = other.getRecentAlerts();
        if (this$recentAlerts == null ? other$recentAlerts != null : !this$recentAlerts.equals(other$recentAlerts)) return false;
        final java.lang.Object this$generatedAt = this.getGeneratedAt();
        final java.lang.Object other$generatedAt = other.getGeneratedAt();
        if (this$generatedAt == null ? other$generatedAt != null : !this$generatedAt.equals(other$generatedAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof FraudDashboardResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $totalActiveAlerts = this.getTotalActiveAlerts();
        result = result * PRIME + (int) ($totalActiveAlerts >>> 32 ^ $totalActiveAlerts);
        final long $alertsLast24Hours = this.getAlertsLast24Hours();
        result = result * PRIME + (int) ($alertsLast24Hours >>> 32 ^ $alertsLast24Hours);
        final long $criticalAlerts = this.getCriticalAlerts();
        result = result * PRIME + (int) ($criticalAlerts >>> 32 ^ $criticalAlerts);
        final java.lang.Object $recentAlerts = this.getRecentAlerts();
        result = result * PRIME + ($recentAlerts == null ? 43 : $recentAlerts.hashCode());
        final java.lang.Object $generatedAt = this.getGeneratedAt();
        result = result * PRIME + ($generatedAt == null ? 43 : $generatedAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "FraudDashboardResponse(totalActiveAlerts=" + this.getTotalActiveAlerts() + ", alertsLast24Hours=" + this.getAlertsLast24Hours() + ", criticalAlerts=" + this.getCriticalAlerts() + ", recentAlerts=" + this.getRecentAlerts() + ", generatedAt=" + this.getGeneratedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudDashboardResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudDashboardResponse(final long totalActiveAlerts, final long alertsLast24Hours, final long criticalAlerts, final List<FraudAlertResponse> recentAlerts, final Instant generatedAt) {
        this.totalActiveAlerts = totalActiveAlerts;
        this.alertsLast24Hours = alertsLast24Hours;
        this.criticalAlerts = criticalAlerts;
        this.recentAlerts = recentAlerts;
        this.generatedAt = generatedAt;
    }
}
