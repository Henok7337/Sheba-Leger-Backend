package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

public class AllReportsSummaryResponse {
    private long totalGroups;
    private long activeGroups;
    private long totalLoans;
    private long overdueLoans;
    private BigDecimal totalCapitalETB;
    private Instant generatedAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class AllReportsSummaryResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long totalGroups;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long activeGroups;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long totalLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long overdueLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalCapitalETB;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant generatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        AllReportsSummaryResponseBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse.AllReportsSummaryResponseBuilder totalGroups(final long totalGroups) {
            this.totalGroups = totalGroups;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse.AllReportsSummaryResponseBuilder activeGroups(final long activeGroups) {
            this.activeGroups = activeGroups;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse.AllReportsSummaryResponseBuilder totalLoans(final long totalLoans) {
            this.totalLoans = totalLoans;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse.AllReportsSummaryResponseBuilder overdueLoans(final long overdueLoans) {
            this.overdueLoans = overdueLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse.AllReportsSummaryResponseBuilder totalCapitalETB(final BigDecimal totalCapitalETB) {
            this.totalCapitalETB = totalCapitalETB;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse.AllReportsSummaryResponseBuilder generatedAt(final Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AllReportsSummaryResponse build() {
            return new AllReportsSummaryResponse(this.totalGroups, this.activeGroups, this.totalLoans, this.overdueLoans, this.totalCapitalETB, this.generatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "AllReportsSummaryResponse.AllReportsSummaryResponseBuilder(totalGroups=" + this.totalGroups + ", activeGroups=" + this.activeGroups + ", totalLoans=" + this.totalLoans + ", overdueLoans=" + this.overdueLoans + ", totalCapitalETB=" + this.totalCapitalETB + ", generatedAt=" + this.generatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static AllReportsSummaryResponse.AllReportsSummaryResponseBuilder builder() {
        return new AllReportsSummaryResponse.AllReportsSummaryResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getTotalGroups() {
        return this.totalGroups;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getActiveGroups() {
        return this.activeGroups;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getTotalLoans() {
        return this.totalLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getOverdueLoans() {
        return this.overdueLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalCapitalETB() {
        return this.totalCapitalETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getGeneratedAt() {
        return this.generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalGroups(final long totalGroups) {
        this.totalGroups = totalGroups;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActiveGroups(final long activeGroups) {
        this.activeGroups = activeGroups;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalLoans(final long totalLoans) {
        this.totalLoans = totalLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setOverdueLoans(final long overdueLoans) {
        this.overdueLoans = overdueLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalCapitalETB(final BigDecimal totalCapitalETB) {
        this.totalCapitalETB = totalCapitalETB;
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
        if (!(o instanceof AllReportsSummaryResponse)) return false;
        final AllReportsSummaryResponse other = (AllReportsSummaryResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getTotalGroups() != other.getTotalGroups()) return false;
        if (this.getActiveGroups() != other.getActiveGroups()) return false;
        if (this.getTotalLoans() != other.getTotalLoans()) return false;
        if (this.getOverdueLoans() != other.getOverdueLoans()) return false;
        final java.lang.Object this$totalCapitalETB = this.getTotalCapitalETB();
        final java.lang.Object other$totalCapitalETB = other.getTotalCapitalETB();
        if (this$totalCapitalETB == null ? other$totalCapitalETB != null : !this$totalCapitalETB.equals(other$totalCapitalETB)) return false;
        final java.lang.Object this$generatedAt = this.getGeneratedAt();
        final java.lang.Object other$generatedAt = other.getGeneratedAt();
        if (this$generatedAt == null ? other$generatedAt != null : !this$generatedAt.equals(other$generatedAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof AllReportsSummaryResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $totalGroups = this.getTotalGroups();
        result = result * PRIME + (int) ($totalGroups >>> 32 ^ $totalGroups);
        final long $activeGroups = this.getActiveGroups();
        result = result * PRIME + (int) ($activeGroups >>> 32 ^ $activeGroups);
        final long $totalLoans = this.getTotalLoans();
        result = result * PRIME + (int) ($totalLoans >>> 32 ^ $totalLoans);
        final long $overdueLoans = this.getOverdueLoans();
        result = result * PRIME + (int) ($overdueLoans >>> 32 ^ $overdueLoans);
        final java.lang.Object $totalCapitalETB = this.getTotalCapitalETB();
        result = result * PRIME + ($totalCapitalETB == null ? 43 : $totalCapitalETB.hashCode());
        final java.lang.Object $generatedAt = this.getGeneratedAt();
        result = result * PRIME + ($generatedAt == null ? 43 : $generatedAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "AllReportsSummaryResponse(totalGroups=" + this.getTotalGroups() + ", activeGroups=" + this.getActiveGroups() + ", totalLoans=" + this.getTotalLoans() + ", overdueLoans=" + this.getOverdueLoans() + ", totalCapitalETB=" + this.getTotalCapitalETB() + ", generatedAt=" + this.getGeneratedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AllReportsSummaryResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AllReportsSummaryResponse(final long totalGroups, final long activeGroups, final long totalLoans, final long overdueLoans, final BigDecimal totalCapitalETB, final Instant generatedAt) {
        this.totalGroups = totalGroups;
        this.activeGroups = activeGroups;
        this.totalLoans = totalLoans;
        this.overdueLoans = overdueLoans;
        this.totalCapitalETB = totalCapitalETB;
        this.generatedAt = generatedAt;
    }
}
