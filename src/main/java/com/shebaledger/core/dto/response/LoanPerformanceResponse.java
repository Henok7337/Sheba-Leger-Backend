package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

public class LoanPerformanceResponse {
    private long totalLoans;
    private long activeLoans;
    private long paidLoans;
    private long overdueLoans;
    private long defaultedLoans;
    private BigDecimal totalDisbursedETB;
    private BigDecimal totalRepaidETB;
    private BigDecimal outstandingBalanceETB;
    private double repaymentRatePct;
    private double defaultRatePct;
    private Instant generatedAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class LoanPerformanceResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long totalLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long activeLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long paidLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long overdueLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long defaultedLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalDisbursedETB;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalRepaidETB;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal outstandingBalanceETB;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private double repaymentRatePct;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private double defaultRatePct;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant generatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        LoanPerformanceResponseBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder totalLoans(final long totalLoans) {
            this.totalLoans = totalLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder activeLoans(final long activeLoans) {
            this.activeLoans = activeLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder paidLoans(final long paidLoans) {
            this.paidLoans = paidLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder overdueLoans(final long overdueLoans) {
            this.overdueLoans = overdueLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder defaultedLoans(final long defaultedLoans) {
            this.defaultedLoans = defaultedLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder totalDisbursedETB(final BigDecimal totalDisbursedETB) {
            this.totalDisbursedETB = totalDisbursedETB;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder totalRepaidETB(final BigDecimal totalRepaidETB) {
            this.totalRepaidETB = totalRepaidETB;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder outstandingBalanceETB(final BigDecimal outstandingBalanceETB) {
            this.outstandingBalanceETB = outstandingBalanceETB;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder repaymentRatePct(final double repaymentRatePct) {
            this.repaymentRatePct = repaymentRatePct;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder defaultRatePct(final double defaultRatePct) {
            this.defaultRatePct = defaultRatePct;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse.LoanPerformanceResponseBuilder generatedAt(final Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public LoanPerformanceResponse build() {
            return new LoanPerformanceResponse(this.totalLoans, this.activeLoans, this.paidLoans, this.overdueLoans, this.defaultedLoans, this.totalDisbursedETB, this.totalRepaidETB, this.outstandingBalanceETB, this.repaymentRatePct, this.defaultRatePct, this.generatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "LoanPerformanceResponse.LoanPerformanceResponseBuilder(totalLoans=" + this.totalLoans + ", activeLoans=" + this.activeLoans + ", paidLoans=" + this.paidLoans + ", overdueLoans=" + this.overdueLoans + ", defaultedLoans=" + this.defaultedLoans + ", totalDisbursedETB=" + this.totalDisbursedETB + ", totalRepaidETB=" + this.totalRepaidETB + ", outstandingBalanceETB=" + this.outstandingBalanceETB + ", repaymentRatePct=" + this.repaymentRatePct + ", defaultRatePct=" + this.defaultRatePct + ", generatedAt=" + this.generatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static LoanPerformanceResponse.LoanPerformanceResponseBuilder builder() {
        return new LoanPerformanceResponse.LoanPerformanceResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getTotalLoans() {
        return this.totalLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getActiveLoans() {
        return this.activeLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getPaidLoans() {
        return this.paidLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getOverdueLoans() {
        return this.overdueLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getDefaultedLoans() {
        return this.defaultedLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalDisbursedETB() {
        return this.totalDisbursedETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalRepaidETB() {
        return this.totalRepaidETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getOutstandingBalanceETB() {
        return this.outstandingBalanceETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public double getRepaymentRatePct() {
        return this.repaymentRatePct;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public double getDefaultRatePct() {
        return this.defaultRatePct;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getGeneratedAt() {
        return this.generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalLoans(final long totalLoans) {
        this.totalLoans = totalLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActiveLoans(final long activeLoans) {
        this.activeLoans = activeLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPaidLoans(final long paidLoans) {
        this.paidLoans = paidLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setOverdueLoans(final long overdueLoans) {
        this.overdueLoans = overdueLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDefaultedLoans(final long defaultedLoans) {
        this.defaultedLoans = defaultedLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalDisbursedETB(final BigDecimal totalDisbursedETB) {
        this.totalDisbursedETB = totalDisbursedETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalRepaidETB(final BigDecimal totalRepaidETB) {
        this.totalRepaidETB = totalRepaidETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setOutstandingBalanceETB(final BigDecimal outstandingBalanceETB) {
        this.outstandingBalanceETB = outstandingBalanceETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRepaymentRatePct(final double repaymentRatePct) {
        this.repaymentRatePct = repaymentRatePct;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDefaultRatePct(final double defaultRatePct) {
        this.defaultRatePct = defaultRatePct;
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
        if (!(o instanceof LoanPerformanceResponse)) return false;
        final LoanPerformanceResponse other = (LoanPerformanceResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getTotalLoans() != other.getTotalLoans()) return false;
        if (this.getActiveLoans() != other.getActiveLoans()) return false;
        if (this.getPaidLoans() != other.getPaidLoans()) return false;
        if (this.getOverdueLoans() != other.getOverdueLoans()) return false;
        if (this.getDefaultedLoans() != other.getDefaultedLoans()) return false;
        if (java.lang.Double.compare(this.getRepaymentRatePct(), other.getRepaymentRatePct()) != 0) return false;
        if (java.lang.Double.compare(this.getDefaultRatePct(), other.getDefaultRatePct()) != 0) return false;
        final java.lang.Object this$totalDisbursedETB = this.getTotalDisbursedETB();
        final java.lang.Object other$totalDisbursedETB = other.getTotalDisbursedETB();
        if (this$totalDisbursedETB == null ? other$totalDisbursedETB != null : !this$totalDisbursedETB.equals(other$totalDisbursedETB)) return false;
        final java.lang.Object this$totalRepaidETB = this.getTotalRepaidETB();
        final java.lang.Object other$totalRepaidETB = other.getTotalRepaidETB();
        if (this$totalRepaidETB == null ? other$totalRepaidETB != null : !this$totalRepaidETB.equals(other$totalRepaidETB)) return false;
        final java.lang.Object this$outstandingBalanceETB = this.getOutstandingBalanceETB();
        final java.lang.Object other$outstandingBalanceETB = other.getOutstandingBalanceETB();
        if (this$outstandingBalanceETB == null ? other$outstandingBalanceETB != null : !this$outstandingBalanceETB.equals(other$outstandingBalanceETB)) return false;
        final java.lang.Object this$generatedAt = this.getGeneratedAt();
        final java.lang.Object other$generatedAt = other.getGeneratedAt();
        if (this$generatedAt == null ? other$generatedAt != null : !this$generatedAt.equals(other$generatedAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof LoanPerformanceResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $totalLoans = this.getTotalLoans();
        result = result * PRIME + (int) ($totalLoans >>> 32 ^ $totalLoans);
        final long $activeLoans = this.getActiveLoans();
        result = result * PRIME + (int) ($activeLoans >>> 32 ^ $activeLoans);
        final long $paidLoans = this.getPaidLoans();
        result = result * PRIME + (int) ($paidLoans >>> 32 ^ $paidLoans);
        final long $overdueLoans = this.getOverdueLoans();
        result = result * PRIME + (int) ($overdueLoans >>> 32 ^ $overdueLoans);
        final long $defaultedLoans = this.getDefaultedLoans();
        result = result * PRIME + (int) ($defaultedLoans >>> 32 ^ $defaultedLoans);
        final long $repaymentRatePct = java.lang.Double.doubleToLongBits(this.getRepaymentRatePct());
        result = result * PRIME + (int) ($repaymentRatePct >>> 32 ^ $repaymentRatePct);
        final long $defaultRatePct = java.lang.Double.doubleToLongBits(this.getDefaultRatePct());
        result = result * PRIME + (int) ($defaultRatePct >>> 32 ^ $defaultRatePct);
        final java.lang.Object $totalDisbursedETB = this.getTotalDisbursedETB();
        result = result * PRIME + ($totalDisbursedETB == null ? 43 : $totalDisbursedETB.hashCode());
        final java.lang.Object $totalRepaidETB = this.getTotalRepaidETB();
        result = result * PRIME + ($totalRepaidETB == null ? 43 : $totalRepaidETB.hashCode());
        final java.lang.Object $outstandingBalanceETB = this.getOutstandingBalanceETB();
        result = result * PRIME + ($outstandingBalanceETB == null ? 43 : $outstandingBalanceETB.hashCode());
        final java.lang.Object $generatedAt = this.getGeneratedAt();
        result = result * PRIME + ($generatedAt == null ? 43 : $generatedAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "LoanPerformanceResponse(totalLoans=" + this.getTotalLoans() + ", activeLoans=" + this.getActiveLoans() + ", paidLoans=" + this.getPaidLoans() + ", overdueLoans=" + this.getOverdueLoans() + ", defaultedLoans=" + this.getDefaultedLoans() + ", totalDisbursedETB=" + this.getTotalDisbursedETB() + ", totalRepaidETB=" + this.getTotalRepaidETB() + ", outstandingBalanceETB=" + this.getOutstandingBalanceETB() + ", repaymentRatePct=" + this.getRepaymentRatePct() + ", defaultRatePct=" + this.getDefaultRatePct() + ", generatedAt=" + this.getGeneratedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LoanPerformanceResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public LoanPerformanceResponse(final long totalLoans, final long activeLoans, final long paidLoans, final long overdueLoans, final long defaultedLoans, final BigDecimal totalDisbursedETB, final BigDecimal totalRepaidETB, final BigDecimal outstandingBalanceETB, final double repaymentRatePct, final double defaultRatePct, final Instant generatedAt) {
        this.totalLoans = totalLoans;
        this.activeLoans = activeLoans;
        this.paidLoans = paidLoans;
        this.overdueLoans = overdueLoans;
        this.defaultedLoans = defaultedLoans;
        this.totalDisbursedETB = totalDisbursedETB;
        this.totalRepaidETB = totalRepaidETB;
        this.outstandingBalanceETB = outstandingBalanceETB;
        this.repaymentRatePct = repaymentRatePct;
        this.defaultRatePct = defaultRatePct;
        this.generatedAt = generatedAt;
    }
}
