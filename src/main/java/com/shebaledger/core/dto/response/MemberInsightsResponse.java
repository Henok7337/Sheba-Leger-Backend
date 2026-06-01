package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public class MemberInsightsResponse {
    private int totalMembers;
    private double averageConsistencyScore;
    private List<MemberStat> members;
    private Instant generatedAt;


    public static class MemberStat {
        private UUID memberId;
        private String fullName;
        private String phoneNumber;
        private String status;
        private int consistencyScore;
        private int activeLoans;
        private BigDecimal totalSavings;
        private BigDecimal totalShares;
        private int creditScore;
        private String riskLevel;
        private double attendanceRate;
        private double repaymentRate;
        private double savingsFactor;


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public static class MemberStatBuilder {
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private UUID memberId;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String fullName;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String phoneNumber;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private String status;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private int consistencyScore;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private int activeLoans;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private BigDecimal totalSavings;
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            private BigDecimal totalShares;

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            MemberStatBuilder() {
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder memberId(final UUID memberId) {
                this.memberId = memberId;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder fullName(final String fullName) {
                this.fullName = fullName;
                return this;
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder phoneNumber(final String phoneNumber) {
                this.phoneNumber = phoneNumber;
                return this;
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder status(final String status) {
                this.status = status;
                return this;
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder consistencyScore(final int consistencyScore) {
                this.consistencyScore = consistencyScore;
                return this;
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder activeLoans(final int activeLoans) {
                this.activeLoans = activeLoans;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder totalSavings(final BigDecimal totalSavings) {
                this.totalSavings = totalSavings;
                return this;
            }


            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat.MemberStatBuilder totalShares(final BigDecimal totalShares) {
                this.totalShares = totalShares;
                return this;
            }

            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public MemberInsightsResponse.MemberStat build() {
                return new MemberInsightsResponse.MemberStat(this.memberId, this.fullName, this.phoneNumber, this.status, this.consistencyScore, this.activeLoans, this.totalSavings, this.totalShares);
            }

            @java.lang.Override
            @java.lang.SuppressWarnings("all")
            @lombok.Generated
            public java.lang.String toString() {
                return "MemberInsightsResponse.MemberStat.MemberStatBuilder(memberId=" + this.memberId + ", fullName=" + this.fullName + ", phoneNumber=" + this.phoneNumber + ", status=" + this.status + ", consistencyScore=" + this.consistencyScore + ", activeLoans=" + this.activeLoans + ", totalSavings=" + this.totalSavings + ", totalShares=" + this.totalShares + ")";
            }
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public static MemberInsightsResponse.MemberStat.MemberStatBuilder builder() {
            return new MemberInsightsResponse.MemberStat.MemberStatBuilder();
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UUID getMemberId() {
            return this.memberId;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getFullName() {
            return this.fullName;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getPhoneNumber() {
            return this.phoneNumber;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public String getStatus() {
            return this.status;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public int getConsistencyScore() {
            return this.consistencyScore;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public int getActiveLoans() {
            return this.activeLoans;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BigDecimal getTotalSavings() {
            return this.totalSavings;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BigDecimal getTotalShares() {
            return this.totalShares;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setMemberId(final UUID memberId) {
            this.memberId = memberId;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setFullName(final String fullName) {
            this.fullName = fullName;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setPhoneNumber(final String phoneNumber) {
            this.phoneNumber = phoneNumber;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setStatus(final String status) {
            this.status = status;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setConsistencyScore(final int consistencyScore) {
            this.consistencyScore = consistencyScore;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setActiveLoans(final int activeLoans) {
            this.activeLoans = activeLoans;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setTotalSavings(final BigDecimal totalSavings) {
            this.totalSavings = totalSavings;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public void setTotalShares(final BigDecimal totalShares) {
            this.totalShares = totalShares;
        }

        public int getCreditScore() { return this.creditScore; }
        public void setCreditScore(final int creditScore) { this.creditScore = creditScore; }

        public String getRiskLevel() { return this.riskLevel; }
        public void setRiskLevel(final String riskLevel) { this.riskLevel = riskLevel; }

        public double getAttendanceRate() { return this.attendanceRate; }
        public void setAttendanceRate(final double attendanceRate) { this.attendanceRate = attendanceRate; }

        public double getRepaymentRate() { return this.repaymentRate; }
        public void setRepaymentRate(final double repaymentRate) { this.repaymentRate = repaymentRate; }

        public double getSavingsFactor() { return this.savingsFactor; }
        public void setSavingsFactor(final double savingsFactor) { this.savingsFactor = savingsFactor; }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public boolean equals(final java.lang.Object o) {
            if (o == this) return true;
            if (!(o instanceof MemberInsightsResponse.MemberStat)) return false;
            final MemberInsightsResponse.MemberStat other = (MemberInsightsResponse.MemberStat) o;
            if (!other.canEqual((java.lang.Object) this)) return false;
            if (this.getConsistencyScore() != other.getConsistencyScore()) return false;
            if (this.getActiveLoans() != other.getActiveLoans()) return false;
            final java.lang.Object this$memberId = this.getMemberId();
            final java.lang.Object other$memberId = other.getMemberId();
            if (this$memberId == null ? other$memberId != null : !this$memberId.equals(other$memberId)) return false;
            final java.lang.Object this$fullName = this.getFullName();
            final java.lang.Object other$fullName = other.getFullName();
            if (this$fullName == null ? other$fullName != null : !this$fullName.equals(other$fullName)) return false;
            final java.lang.Object this$phoneNumber = this.getPhoneNumber();
            final java.lang.Object other$phoneNumber = other.getPhoneNumber();
            if (this$phoneNumber == null ? other$phoneNumber != null : !this$phoneNumber.equals(other$phoneNumber)) return false;
            final java.lang.Object this$status = this.getStatus();
            final java.lang.Object other$status = other.getStatus();
            if (this$status == null ? other$status != null : !this$status.equals(other$status)) return false;
            final java.lang.Object this$totalSavings = this.getTotalSavings();
            final java.lang.Object other$totalSavings = other.getTotalSavings();
            if (this$totalSavings == null ? other$totalSavings != null : !this$totalSavings.equals(other$totalSavings)) return false;
            final java.lang.Object this$totalShares = this.getTotalShares();
            final java.lang.Object other$totalShares = other.getTotalShares();
            if (this$totalShares == null ? other$totalShares != null : !this$totalShares.equals(other$totalShares)) return false;
            return true;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        protected boolean canEqual(final java.lang.Object other) {
            return other instanceof MemberInsightsResponse.MemberStat;
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public int hashCode() {
            final int PRIME = 59;
            int result = 1;
            result = result * PRIME + this.getConsistencyScore();
            result = result * PRIME + this.getActiveLoans();
            final java.lang.Object $memberId = this.getMemberId();
            result = result * PRIME + ($memberId == null ? 43 : $memberId.hashCode());
            final java.lang.Object $fullName = this.getFullName();
            result = result * PRIME + ($fullName == null ? 43 : $fullName.hashCode());
            final java.lang.Object $phoneNumber = this.getPhoneNumber();
            result = result * PRIME + ($phoneNumber == null ? 43 : $phoneNumber.hashCode());
            final java.lang.Object $status = this.getStatus();
            result = result * PRIME + ($status == null ? 43 : $status.hashCode());
            final java.lang.Object $totalSavings = this.getTotalSavings();
            result = result * PRIME + ($totalSavings == null ? 43 : $totalSavings.hashCode());
            final java.lang.Object $totalShares = this.getTotalShares();
            result = result * PRIME + ($totalShares == null ? 43 : $totalShares.hashCode());
            return result;
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "MemberInsightsResponse.MemberStat(memberId=" + this.getMemberId() + ", fullName=" + this.getFullName() + ", phoneNumber=" + this.getPhoneNumber() + ", status=" + this.getStatus() + ", consistencyScore=" + this.getConsistencyScore() + ", activeLoans=" + this.getActiveLoans() + ", totalSavings=" + this.getTotalSavings() + ", totalShares=" + this.getTotalShares() + ")";
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberStat() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberStat(final UUID memberId, final String fullName, final String phoneNumber, final String status, final int consistencyScore, final int activeLoans, final BigDecimal totalSavings, final BigDecimal totalShares) {
            this.memberId = memberId;
            this.fullName = fullName;
            this.phoneNumber = phoneNumber;
            this.status = status;
            this.consistencyScore = consistencyScore;
            this.activeLoans = activeLoans;
            this.totalSavings = totalSavings;
            this.totalShares = totalShares;
        }
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class MemberInsightsResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private int totalMembers;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private double averageConsistencyScore;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private List<MemberStat> members;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant generatedAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        MemberInsightsResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberInsightsResponse.MemberInsightsResponseBuilder totalMembers(final int totalMembers) {
            this.totalMembers = totalMembers;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberInsightsResponse.MemberInsightsResponseBuilder averageConsistencyScore(final double averageConsistencyScore) {
            this.averageConsistencyScore = averageConsistencyScore;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberInsightsResponse.MemberInsightsResponseBuilder members(final List<MemberStat> members) {
            this.members = members;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberInsightsResponse.MemberInsightsResponseBuilder generatedAt(final Instant generatedAt) {
            this.generatedAt = generatedAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public MemberInsightsResponse build() {
            return new MemberInsightsResponse(this.totalMembers, this.averageConsistencyScore, this.members, this.generatedAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "MemberInsightsResponse.MemberInsightsResponseBuilder(totalMembers=" + this.totalMembers + ", averageConsistencyScore=" + this.averageConsistencyScore + ", members=" + this.members + ", generatedAt=" + this.generatedAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static MemberInsightsResponse.MemberInsightsResponseBuilder builder() {
        return new MemberInsightsResponse.MemberInsightsResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int getTotalMembers() {
        return this.totalMembers;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public double getAverageConsistencyScore() {
        return this.averageConsistencyScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public List<MemberStat> getMembers() {
        return this.members;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getGeneratedAt() {
        return this.generatedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalMembers(final int totalMembers) {
        this.totalMembers = totalMembers;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAverageConsistencyScore(final double averageConsistencyScore) {
        this.averageConsistencyScore = averageConsistencyScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMembers(final List<MemberStat> members) {
        this.members = members;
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
        if (!(o instanceof MemberInsightsResponse)) return false;
        final MemberInsightsResponse other = (MemberInsightsResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getTotalMembers() != other.getTotalMembers()) return false;
        if (java.lang.Double.compare(this.getAverageConsistencyScore(), other.getAverageConsistencyScore()) != 0) return false;
        final java.lang.Object this$members = this.getMembers();
        final java.lang.Object other$members = other.getMembers();
        if (this$members == null ? other$members != null : !this$members.equals(other$members)) return false;
        final java.lang.Object this$generatedAt = this.getGeneratedAt();
        final java.lang.Object other$generatedAt = other.getGeneratedAt();
        if (this$generatedAt == null ? other$generatedAt != null : !this$generatedAt.equals(other$generatedAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof MemberInsightsResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        result = result * PRIME + this.getTotalMembers();
        final long $averageConsistencyScore = java.lang.Double.doubleToLongBits(this.getAverageConsistencyScore());
        result = result * PRIME + (int) ($averageConsistencyScore >>> 32 ^ $averageConsistencyScore);
        final java.lang.Object $members = this.getMembers();
        result = result * PRIME + ($members == null ? 43 : $members.hashCode());
        final java.lang.Object $generatedAt = this.getGeneratedAt();
        result = result * PRIME + ($generatedAt == null ? 43 : $generatedAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "MemberInsightsResponse(totalMembers=" + this.getTotalMembers() + ", averageConsistencyScore=" + this.getAverageConsistencyScore() + ", members=" + this.getMembers() + ", generatedAt=" + this.getGeneratedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public MemberInsightsResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public MemberInsightsResponse(final int totalMembers, final double averageConsistencyScore, final List<MemberStat> members, final Instant generatedAt) {
        this.totalMembers = totalMembers;
        this.averageConsistencyScore = averageConsistencyScore;
        this.members = members;
        this.generatedAt = generatedAt;
    }
}
