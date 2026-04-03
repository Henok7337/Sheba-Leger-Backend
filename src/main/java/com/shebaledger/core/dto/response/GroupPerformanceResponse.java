package com.shebaledger.core.dto.response;

import lombok.*;
import java.math.BigDecimal;
import java.util.UUID;

public class GroupPerformanceResponse {
    private UUID groupId;
    private String groupName;
    private String status;
    private String locationName;
    private BigDecimal totalCapital;
    private BigDecimal outstandingLoanBalance;
    private BigDecimal shareValue;
    private BigDecimal interestRate;
    private long memberCount;
    private long activeLoans;
    private double averageConsistencyScore;
    private double averageLoanRiskScore;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class GroupPerformanceResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID groupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String groupName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String status;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String locationName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal totalCapital;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal outstandingLoanBalance;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal shareValue;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BigDecimal interestRate;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long memberCount;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long activeLoans;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private double averageConsistencyScore;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private double averageLoanRiskScore;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        GroupPerformanceResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder groupId(final UUID groupId) {
            this.groupId = groupId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder groupName(final String groupName) {
            this.groupName = groupName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder status(final String status) {
            this.status = status;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder locationName(final String locationName) {
            this.locationName = locationName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder totalCapital(final BigDecimal totalCapital) {
            this.totalCapital = totalCapital;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder outstandingLoanBalance(final BigDecimal outstandingLoanBalance) {
            this.outstandingLoanBalance = outstandingLoanBalance;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder shareValue(final BigDecimal shareValue) {
            this.shareValue = shareValue;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder interestRate(final BigDecimal interestRate) {
            this.interestRate = interestRate;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder memberCount(final long memberCount) {
            this.memberCount = memberCount;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder activeLoans(final long activeLoans) {
            this.activeLoans = activeLoans;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder averageConsistencyScore(final double averageConsistencyScore) {
            this.averageConsistencyScore = averageConsistencyScore;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse.GroupPerformanceResponseBuilder averageLoanRiskScore(final double averageLoanRiskScore) {
            this.averageLoanRiskScore = averageLoanRiskScore;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public GroupPerformanceResponse build() {
            return new GroupPerformanceResponse(this.groupId, this.groupName, this.status, this.locationName, this.totalCapital, this.outstandingLoanBalance, this.shareValue, this.interestRate, this.memberCount, this.activeLoans, this.averageConsistencyScore, this.averageLoanRiskScore);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "GroupPerformanceResponse.GroupPerformanceResponseBuilder(groupId=" + this.groupId + ", groupName=" + this.groupName + ", status=" + this.status + ", locationName=" + this.locationName + ", totalCapital=" + this.totalCapital + ", outstandingLoanBalance=" + this.outstandingLoanBalance + ", shareValue=" + this.shareValue + ", interestRate=" + this.interestRate + ", memberCount=" + this.memberCount + ", activeLoans=" + this.activeLoans + ", averageConsistencyScore=" + this.averageConsistencyScore + ", averageLoanRiskScore=" + this.averageLoanRiskScore + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static GroupPerformanceResponse.GroupPerformanceResponseBuilder builder() {
        return new GroupPerformanceResponse.GroupPerformanceResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getGroupId() {
        return this.groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getGroupName() {
        return this.groupName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getLocationName() {
        return this.locationName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getTotalCapital() {
        return this.totalCapital;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getOutstandingLoanBalance() {
        return this.outstandingLoanBalance;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getShareValue() {
        return this.shareValue;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BigDecimal getInterestRate() {
        return this.interestRate;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getMemberCount() {
        return this.memberCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getActiveLoans() {
        return this.activeLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public double getAverageConsistencyScore() {
        return this.averageConsistencyScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public double getAverageLoanRiskScore() {
        return this.averageLoanRiskScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupId(final UUID groupId) {
        this.groupId = groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupName(final String groupName) {
        this.groupName = groupName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final String status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLocationName(final String locationName) {
        this.locationName = locationName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTotalCapital(final BigDecimal totalCapital) {
        this.totalCapital = totalCapital;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setOutstandingLoanBalance(final BigDecimal outstandingLoanBalance) {
        this.outstandingLoanBalance = outstandingLoanBalance;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setShareValue(final BigDecimal shareValue) {
        this.shareValue = shareValue;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setInterestRate(final BigDecimal interestRate) {
        this.interestRate = interestRate;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMemberCount(final long memberCount) {
        this.memberCount = memberCount;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActiveLoans(final long activeLoans) {
        this.activeLoans = activeLoans;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAverageConsistencyScore(final double averageConsistencyScore) {
        this.averageConsistencyScore = averageConsistencyScore;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAverageLoanRiskScore(final double averageLoanRiskScore) {
        this.averageLoanRiskScore = averageLoanRiskScore;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof GroupPerformanceResponse)) return false;
        final GroupPerformanceResponse other = (GroupPerformanceResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getMemberCount() != other.getMemberCount()) return false;
        if (this.getActiveLoans() != other.getActiveLoans()) return false;
        if (java.lang.Double.compare(this.getAverageConsistencyScore(), other.getAverageConsistencyScore()) != 0) return false;
        if (java.lang.Double.compare(this.getAverageLoanRiskScore(), other.getAverageLoanRiskScore()) != 0) return false;
        final java.lang.Object this$groupId = this.getGroupId();
        final java.lang.Object other$groupId = other.getGroupId();
        if (this$groupId == null ? other$groupId != null : !this$groupId.equals(other$groupId)) return false;
        final java.lang.Object this$groupName = this.getGroupName();
        final java.lang.Object other$groupName = other.getGroupName();
        if (this$groupName == null ? other$groupName != null : !this$groupName.equals(other$groupName)) return false;
        final java.lang.Object this$status = this.getStatus();
        final java.lang.Object other$status = other.getStatus();
        if (this$status == null ? other$status != null : !this$status.equals(other$status)) return false;
        final java.lang.Object this$locationName = this.getLocationName();
        final java.lang.Object other$locationName = other.getLocationName();
        if (this$locationName == null ? other$locationName != null : !this$locationName.equals(other$locationName)) return false;
        final java.lang.Object this$totalCapital = this.getTotalCapital();
        final java.lang.Object other$totalCapital = other.getTotalCapital();
        if (this$totalCapital == null ? other$totalCapital != null : !this$totalCapital.equals(other$totalCapital)) return false;
        final java.lang.Object this$outstandingLoanBalance = this.getOutstandingLoanBalance();
        final java.lang.Object other$outstandingLoanBalance = other.getOutstandingLoanBalance();
        if (this$outstandingLoanBalance == null ? other$outstandingLoanBalance != null : !this$outstandingLoanBalance.equals(other$outstandingLoanBalance)) return false;
        final java.lang.Object this$shareValue = this.getShareValue();
        final java.lang.Object other$shareValue = other.getShareValue();
        if (this$shareValue == null ? other$shareValue != null : !this$shareValue.equals(other$shareValue)) return false;
        final java.lang.Object this$interestRate = this.getInterestRate();
        final java.lang.Object other$interestRate = other.getInterestRate();
        if (this$interestRate == null ? other$interestRate != null : !this$interestRate.equals(other$interestRate)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof GroupPerformanceResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $memberCount = this.getMemberCount();
        result = result * PRIME + (int) ($memberCount >>> 32 ^ $memberCount);
        final long $activeLoans = this.getActiveLoans();
        result = result * PRIME + (int) ($activeLoans >>> 32 ^ $activeLoans);
        final long $averageConsistencyScore = java.lang.Double.doubleToLongBits(this.getAverageConsistencyScore());
        result = result * PRIME + (int) ($averageConsistencyScore >>> 32 ^ $averageConsistencyScore);
        final long $averageLoanRiskScore = java.lang.Double.doubleToLongBits(this.getAverageLoanRiskScore());
        result = result * PRIME + (int) ($averageLoanRiskScore >>> 32 ^ $averageLoanRiskScore);
        final java.lang.Object $groupId = this.getGroupId();
        result = result * PRIME + ($groupId == null ? 43 : $groupId.hashCode());
        final java.lang.Object $groupName = this.getGroupName();
        result = result * PRIME + ($groupName == null ? 43 : $groupName.hashCode());
        final java.lang.Object $status = this.getStatus();
        result = result * PRIME + ($status == null ? 43 : $status.hashCode());
        final java.lang.Object $locationName = this.getLocationName();
        result = result * PRIME + ($locationName == null ? 43 : $locationName.hashCode());
        final java.lang.Object $totalCapital = this.getTotalCapital();
        result = result * PRIME + ($totalCapital == null ? 43 : $totalCapital.hashCode());
        final java.lang.Object $outstandingLoanBalance = this.getOutstandingLoanBalance();
        result = result * PRIME + ($outstandingLoanBalance == null ? 43 : $outstandingLoanBalance.hashCode());
        final java.lang.Object $shareValue = this.getShareValue();
        result = result * PRIME + ($shareValue == null ? 43 : $shareValue.hashCode());
        final java.lang.Object $interestRate = this.getInterestRate();
        result = result * PRIME + ($interestRate == null ? 43 : $interestRate.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "GroupPerformanceResponse(groupId=" + this.getGroupId() + ", groupName=" + this.getGroupName() + ", status=" + this.getStatus() + ", locationName=" + this.getLocationName() + ", totalCapital=" + this.getTotalCapital() + ", outstandingLoanBalance=" + this.getOutstandingLoanBalance() + ", shareValue=" + this.getShareValue() + ", interestRate=" + this.getInterestRate() + ", memberCount=" + this.getMemberCount() + ", activeLoans=" + this.getActiveLoans() + ", averageConsistencyScore=" + this.getAverageConsistencyScore() + ", averageLoanRiskScore=" + this.getAverageLoanRiskScore() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public GroupPerformanceResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public GroupPerformanceResponse(final UUID groupId, final String groupName, final String status, final String locationName, final BigDecimal totalCapital, final BigDecimal outstandingLoanBalance, final BigDecimal shareValue, final BigDecimal interestRate, final long memberCount, final long activeLoans, final double averageConsistencyScore, final double averageLoanRiskScore) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.status = status;
        this.locationName = locationName;
        this.totalCapital = totalCapital;
        this.outstandingLoanBalance = outstandingLoanBalance;
        this.shareValue = shareValue;
        this.interestRate = interestRate;
        this.memberCount = memberCount;
        this.activeLoans = activeLoans;
        this.averageConsistencyScore = averageConsistencyScore;
        this.averageLoanRiskScore = averageLoanRiskScore;
    }
}
