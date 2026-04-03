package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class FraudAlertResponse {
    private UUID alertId;
    private UUID memberId;
    private UUID groupId;
    private String severity;
    private String alertType;
    private String description;
    private String memberName;
    private String resolvedBy;
    private String resolutionNote;
    private boolean isActive;
    private Instant resolvedAt;
    private Instant createdAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class FraudAlertResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID alertId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID memberId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID groupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String severity;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String alertType;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String description;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String memberName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String resolvedBy;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String resolutionNote;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean isActive;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant resolvedAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        FraudAlertResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder alertId(final UUID alertId) {
            this.alertId = alertId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder memberId(final UUID memberId) {
            this.memberId = memberId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder groupId(final UUID groupId) {
            this.groupId = groupId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder severity(final String severity) {
            this.severity = severity;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder alertType(final String alertType) {
            this.alertType = alertType;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder description(final String description) {
            this.description = description;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder memberName(final String memberName) {
            this.memberName = memberName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder resolvedBy(final String resolvedBy) {
            this.resolvedBy = resolvedBy;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder resolutionNote(final String resolutionNote) {
            this.resolutionNote = resolutionNote;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder isActive(final boolean isActive) {
            this.isActive = isActive;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder resolvedAt(final Instant resolvedAt) {
            this.resolvedAt = resolvedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse.FraudAlertResponseBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlertResponse build() {
            return new FraudAlertResponse(this.alertId, this.memberId, this.groupId, this.severity, this.alertType, this.description, this.memberName, this.resolvedBy, this.resolutionNote, this.isActive, this.resolvedAt, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "FraudAlertResponse.FraudAlertResponseBuilder(alertId=" + this.alertId + ", memberId=" + this.memberId + ", groupId=" + this.groupId + ", severity=" + this.severity + ", alertType=" + this.alertType + ", description=" + this.description + ", memberName=" + this.memberName + ", resolvedBy=" + this.resolvedBy + ", resolutionNote=" + this.resolutionNote + ", isActive=" + this.isActive + ", resolvedAt=" + this.resolvedAt + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static FraudAlertResponse.FraudAlertResponseBuilder builder() {
        return new FraudAlertResponse.FraudAlertResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getAlertId() {
        return this.alertId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getMemberId() {
        return this.memberId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getGroupId() {
        return this.groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getSeverity() {
        return this.severity;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getAlertType() {
        return this.alertType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDescription() {
        return this.description;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getMemberName() {
        return this.memberName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getResolvedBy() {
        return this.resolvedBy;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getResolutionNote() {
        return this.resolutionNote;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean isActive() {
        return this.isActive;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getResolvedAt() {
        return this.resolvedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAlertId(final UUID alertId) {
        this.alertId = alertId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMemberId(final UUID memberId) {
        this.memberId = memberId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupId(final UUID groupId) {
        this.groupId = groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSeverity(final String severity) {
        this.severity = severity;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAlertType(final String alertType) {
        this.alertType = alertType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDescription(final String description) {
        this.description = description;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMemberName(final String memberName) {
        this.memberName = memberName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolvedBy(final String resolvedBy) {
        this.resolvedBy = resolvedBy;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolutionNote(final String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActive(final boolean isActive) {
        this.isActive = isActive;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolvedAt(final Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof FraudAlertResponse)) return false;
        final FraudAlertResponse other = (FraudAlertResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.isActive() != other.isActive()) return false;
        final java.lang.Object this$alertId = this.getAlertId();
        final java.lang.Object other$alertId = other.getAlertId();
        if (this$alertId == null ? other$alertId != null : !this$alertId.equals(other$alertId)) return false;
        final java.lang.Object this$memberId = this.getMemberId();
        final java.lang.Object other$memberId = other.getMemberId();
        if (this$memberId == null ? other$memberId != null : !this$memberId.equals(other$memberId)) return false;
        final java.lang.Object this$groupId = this.getGroupId();
        final java.lang.Object other$groupId = other.getGroupId();
        if (this$groupId == null ? other$groupId != null : !this$groupId.equals(other$groupId)) return false;
        final java.lang.Object this$severity = this.getSeverity();
        final java.lang.Object other$severity = other.getSeverity();
        if (this$severity == null ? other$severity != null : !this$severity.equals(other$severity)) return false;
        final java.lang.Object this$alertType = this.getAlertType();
        final java.lang.Object other$alertType = other.getAlertType();
        if (this$alertType == null ? other$alertType != null : !this$alertType.equals(other$alertType)) return false;
        final java.lang.Object this$description = this.getDescription();
        final java.lang.Object other$description = other.getDescription();
        if (this$description == null ? other$description != null : !this$description.equals(other$description)) return false;
        final java.lang.Object this$memberName = this.getMemberName();
        final java.lang.Object other$memberName = other.getMemberName();
        if (this$memberName == null ? other$memberName != null : !this$memberName.equals(other$memberName)) return false;
        final java.lang.Object this$resolvedBy = this.getResolvedBy();
        final java.lang.Object other$resolvedBy = other.getResolvedBy();
        if (this$resolvedBy == null ? other$resolvedBy != null : !this$resolvedBy.equals(other$resolvedBy)) return false;
        final java.lang.Object this$resolutionNote = this.getResolutionNote();
        final java.lang.Object other$resolutionNote = other.getResolutionNote();
        if (this$resolutionNote == null ? other$resolutionNote != null : !this$resolutionNote.equals(other$resolutionNote)) return false;
        final java.lang.Object this$resolvedAt = this.getResolvedAt();
        final java.lang.Object other$resolvedAt = other.getResolvedAt();
        if (this$resolvedAt == null ? other$resolvedAt != null : !this$resolvedAt.equals(other$resolvedAt)) return false;
        final java.lang.Object this$createdAt = this.getCreatedAt();
        final java.lang.Object other$createdAt = other.getCreatedAt();
        if (this$createdAt == null ? other$createdAt != null : !this$createdAt.equals(other$createdAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof FraudAlertResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        result = result * PRIME + (this.isActive() ? 79 : 97);
        final java.lang.Object $alertId = this.getAlertId();
        result = result * PRIME + ($alertId == null ? 43 : $alertId.hashCode());
        final java.lang.Object $memberId = this.getMemberId();
        result = result * PRIME + ($memberId == null ? 43 : $memberId.hashCode());
        final java.lang.Object $groupId = this.getGroupId();
        result = result * PRIME + ($groupId == null ? 43 : $groupId.hashCode());
        final java.lang.Object $severity = this.getSeverity();
        result = result * PRIME + ($severity == null ? 43 : $severity.hashCode());
        final java.lang.Object $alertType = this.getAlertType();
        result = result * PRIME + ($alertType == null ? 43 : $alertType.hashCode());
        final java.lang.Object $description = this.getDescription();
        result = result * PRIME + ($description == null ? 43 : $description.hashCode());
        final java.lang.Object $memberName = this.getMemberName();
        result = result * PRIME + ($memberName == null ? 43 : $memberName.hashCode());
        final java.lang.Object $resolvedBy = this.getResolvedBy();
        result = result * PRIME + ($resolvedBy == null ? 43 : $resolvedBy.hashCode());
        final java.lang.Object $resolutionNote = this.getResolutionNote();
        result = result * PRIME + ($resolutionNote == null ? 43 : $resolutionNote.hashCode());
        final java.lang.Object $resolvedAt = this.getResolvedAt();
        result = result * PRIME + ($resolvedAt == null ? 43 : $resolvedAt.hashCode());
        final java.lang.Object $createdAt = this.getCreatedAt();
        result = result * PRIME + ($createdAt == null ? 43 : $createdAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "FraudAlertResponse(alertId=" + this.getAlertId() + ", memberId=" + this.getMemberId() + ", groupId=" + this.getGroupId() + ", severity=" + this.getSeverity() + ", alertType=" + this.getAlertType() + ", description=" + this.getDescription() + ", memberName=" + this.getMemberName() + ", resolvedBy=" + this.getResolvedBy() + ", resolutionNote=" + this.getResolutionNote() + ", isActive=" + this.isActive() + ", resolvedAt=" + this.getResolvedAt() + ", createdAt=" + this.getCreatedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudAlertResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudAlertResponse(final UUID alertId, final UUID memberId, final UUID groupId, final String severity, final String alertType, final String description, final String memberName, final String resolvedBy, final String resolutionNote, final boolean isActive, final Instant resolvedAt, final Instant createdAt) {
        this.alertId = alertId;
        this.memberId = memberId;
        this.groupId = groupId;
        this.severity = severity;
        this.alertType = alertType;
        this.description = description;
        this.memberName = memberName;
        this.resolvedBy = resolvedBy;
        this.resolutionNote = resolutionNote;
        this.isActive = isActive;
        this.resolvedAt = resolvedAt;
        this.createdAt = createdAt;
    }
}
