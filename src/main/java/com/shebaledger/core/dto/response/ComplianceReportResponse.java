package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;

public class ComplianceReportResponse {
    private Instant periodFrom;
    private Instant periodTo;
    private Instant generatedAt;
    private long totalTransactions;
    private long activeGroupCount;
    private long auditLogEntries;
    private int defaultedLoanCount;
    private BigDecimal totalSavingsCollectedETB;
    private BigDecimal totalRepaymentsReceivedETB;
    private boolean nbeCompliant;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class ComplianceReportResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant periodFrom;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant periodTo;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant generatedAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long totalTransactions;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long activeGroupCount;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long auditLogEntries;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private int defaultedLoanCount;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalSavingsCollectedETB;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalRepaymentsReceivedETB;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean nbeCompliant;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        ComplianceReportResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder periodFrom(final Instant periodFrom) {
            this.periodFrom = periodFrom;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder periodTo(final Instant periodTo) {
            this.periodTo = periodTo;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder generatedAt(final Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder totalTransactions(final long totalTransactions) {
            this.totalTransactions = totalTransactions;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder activeGroupCount(final long activeGroupCount) {
            this.activeGroupCount = activeGroupCount;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder auditLogEntries(final long auditLogEntries) {
            this.auditLogEntries = auditLogEntries;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder defaultedLoanCount(final int defaultedLoanCount) {
            this.defaultedLoanCount = defaultedLoanCount;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder totalSavingsCollectedETB(final BigDecimal totalSavingsCollectedETB) {
            this.totalSavingsCollectedETB = totalSavingsCollectedETB;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder totalRepaymentsReceivedETB(final BigDecimal totalRepaymentsReceivedETB) {
            this.totalRepaymentsReceivedETB = totalRepaymentsReceivedETB;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse.ComplianceReportResponseBuilder nbeCompliant(final boolean nbeCompliant) {
            this.nbeCompliant = nbeCompliant;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ComplianceReportResponse build() {
            return new ComplianceReportResponse(this.periodFrom, this.periodTo, this.generatedAt, this.totalTransactions, this.activeGroupCount, this.auditLogEntries, this.defaultedLoanCount, this.totalSavingsCollectedETB, this.totalRepaymentsReceivedETB, this.nbeCompliant);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "ComplianceReportResponse.ComplianceReportResponseBuilder(periodFrom=" + this.periodFrom + ", periodTo=" + this.periodTo + ", generatedAt=" + this.generatedAt + ", totalTransactions=" + this.totalTransactions + ", activeGroupCount=" + this.activeGroupCount + ", auditLogEntries=" + this.auditLogEntries + ", defaultedLoanCount=" + this.defaultedLoanCount + ", totalSavingsCollectedETB=" + this.totalSavingsCollectedETB + ", totalRepaymentsReceivedETB=" + this.totalRepaymentsReceivedETB + ", nbeCompliant=" + this.nbeCompliant + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static ComplianceReportResponse.ComplianceReportResponseBuilder builder() {
        return new ComplianceReportResponse.ComplianceReportResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getPeriodFrom() {
        return this.periodFrom;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getPeriodTo() {
        return this.periodTo;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getGeneratedAt() {
        return this.generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getTotalTransactions() {
        return this.totalTransactions;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getActiveGroupCount() {
        return this.activeGroupCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getAuditLogEntries() {
        return this.auditLogEntries;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int getDefaultedLoanCount() {
        return this.defaultedLoanCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalSavingsCollectedETB() {
        return this.totalSavingsCollectedETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalRepaymentsReceivedETB() {
        return this.totalRepaymentsReceivedETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean isNbeCompliant() {
        return this.nbeCompliant;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPeriodFrom(final Instant periodFrom) {
        this.periodFrom = periodFrom;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPeriodTo(final Instant periodTo) {
        this.periodTo = periodTo;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGeneratedAt(final Instant generatedAt) {
        this.generatedAt = generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalTransactions(final long totalTransactions) {
        this.totalTransactions = totalTransactions;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActiveGroupCount(final long activeGroupCount) {
        this.activeGroupCount = activeGroupCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAuditLogEntries(final long auditLogEntries) {
        this.auditLogEntries = auditLogEntries;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDefaultedLoanCount(final int defaultedLoanCount) {
        this.defaultedLoanCount = defaultedLoanCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalSavingsCollectedETB(final BigDecimal totalSavingsCollectedETB) {
        this.totalSavingsCollectedETB = totalSavingsCollectedETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalRepaymentsReceivedETB(final BigDecimal totalRepaymentsReceivedETB) {
        this.totalRepaymentsReceivedETB = totalRepaymentsReceivedETB;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setNbeCompliant(final boolean nbeCompliant) {
        this.nbeCompliant = nbeCompliant;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof ComplianceReportResponse)) return false;
        final ComplianceReportResponse other = (ComplianceReportResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getTotalTransactions() != other.getTotalTransactions()) return false;
        if (this.getActiveGroupCount() != other.getActiveGroupCount()) return false;
        if (this.getAuditLogEntries() != other.getAuditLogEntries()) return false;
        if (this.getDefaultedLoanCount() != other.getDefaultedLoanCount()) return false;
        if (this.isNbeCompliant() != other.isNbeCompliant()) return false;
        final java.lang.Object this$periodFrom = this.getPeriodFrom();
        final java.lang.Object other$periodFrom = other.getPeriodFrom();
        if (this$periodFrom == null ? other$periodFrom != null : !this$periodFrom.equals(other$periodFrom)) return false;
        final java.lang.Object this$periodTo = this.getPeriodTo();
        final java.lang.Object other$periodTo = other.getPeriodTo();
        if (this$periodTo == null ? other$periodTo != null : !this$periodTo.equals(other$periodTo)) return false;
        final java.lang.Object this$generatedAt = this.getGeneratedAt();
        final java.lang.Object other$generatedAt = other.getGeneratedAt();
        if (this$generatedAt == null ? other$generatedAt != null : !this$generatedAt.equals(other$generatedAt)) return false;
        final java.lang.Object this$totalSavingsCollectedETB = this.getTotalSavingsCollectedETB();
        final java.lang.Object other$totalSavingsCollectedETB = other.getTotalSavingsCollectedETB();
        if (this$totalSavingsCollectedETB == null ? other$totalSavingsCollectedETB != null : !this$totalSavingsCollectedETB.equals(other$totalSavingsCollectedETB)) return false;
        final java.lang.Object this$totalRepaymentsReceivedETB = this.getTotalRepaymentsReceivedETB();
        final java.lang.Object other$totalRepaymentsReceivedETB = other.getTotalRepaymentsReceivedETB();
        if (this$totalRepaymentsReceivedETB == null ? other$totalRepaymentsReceivedETB != null : !this$totalRepaymentsReceivedETB.equals(other$totalRepaymentsReceivedETB)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof ComplianceReportResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $totalTransactions = this.getTotalTransactions();
        result = result * PRIME + (int) ($totalTransactions >>> 32 ^ $totalTransactions);
        final long $activeGroupCount = this.getActiveGroupCount();
        result = result * PRIME + (int) ($activeGroupCount >>> 32 ^ $activeGroupCount);
        final long $auditLogEntries = this.getAuditLogEntries();
        result = result * PRIME + (int) ($auditLogEntries >>> 32 ^ $auditLogEntries);
        result = result * PRIME + this.getDefaultedLoanCount();
        result = result * PRIME + (this.isNbeCompliant() ? 79 : 97);
        final java.lang.Object $periodFrom = this.getPeriodFrom();
        result = result * PRIME + ($periodFrom == null ? 43 : $periodFrom.hashCode());
        final java.lang.Object $periodTo = this.getPeriodTo();
        result = result * PRIME + ($periodTo == null ? 43 : $periodTo.hashCode());
        final java.lang.Object $generatedAt = this.getGeneratedAt();
        result = result * PRIME + ($generatedAt == null ? 43 : $generatedAt.hashCode());
        final java.lang.Object $totalSavingsCollectedETB = this.getTotalSavingsCollectedETB();
        result = result * PRIME + ($totalSavingsCollectedETB == null ? 43 : $totalSavingsCollectedETB.hashCode());
        final java.lang.Object $totalRepaymentsReceivedETB = this.getTotalRepaymentsReceivedETB();
        result = result * PRIME + ($totalRepaymentsReceivedETB == null ? 43 : $totalRepaymentsReceivedETB.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "ComplianceReportResponse(periodFrom=" + this.getPeriodFrom() + ", periodTo=" + this.getPeriodTo() + ", generatedAt=" + this.getGeneratedAt() + ", totalTransactions=" + this.getTotalTransactions() + ", activeGroupCount=" + this.getActiveGroupCount() + ", auditLogEntries=" + this.getAuditLogEntries() + ", defaultedLoanCount=" + this.getDefaultedLoanCount() + ", totalSavingsCollectedETB=" + this.getTotalSavingsCollectedETB() + ", totalRepaymentsReceivedETB=" + this.getTotalRepaymentsReceivedETB() + ", nbeCompliant=" + this.isNbeCompliant() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ComplianceReportResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ComplianceReportResponse(final Instant periodFrom, final Instant periodTo, final Instant generatedAt, final long totalTransactions, final long activeGroupCount, final long auditLogEntries, final int defaultedLoanCount, final BigDecimal totalSavingsCollectedETB, final BigDecimal totalRepaymentsReceivedETB, final boolean nbeCompliant) {
        this.periodFrom = periodFrom;
        this.periodTo = periodTo;
        this.generatedAt = generatedAt;
        this.totalTransactions = totalTransactions;
        this.activeGroupCount = activeGroupCount;
        this.auditLogEntries = auditLogEntries;
        this.defaultedLoanCount = defaultedLoanCount;
        this.totalSavingsCollectedETB = totalSavingsCollectedETB;
        this.totalRepaymentsReceivedETB = totalRepaymentsReceivedETB;
        this.nbeCompliant = nbeCompliant;
    }
}
