package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class AuditLogResponse {
    private Long logId;
    private String actorId;
    private String actorName;
    private String action;
    private String entityType;
    private String preValue;
    private String postValue;
    private String checksum;
    private String ipAddress;
    private UUID entityId;
    private Instant eventTimestamp;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class AuditLogResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Long logId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String actorId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String actorName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String action;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String entityType;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String preValue;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String postValue;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String checksum;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String ipAddress;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID entityId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant eventTimestamp;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        AuditLogResponseBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder logId(final Long logId) {
            this.logId = logId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder actorId(final String actorId) {
            this.actorId = actorId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder actorName(final String actorName) {
            this.actorName = actorName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder action(final String action) {
            this.action = action;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder entityType(final String entityType) {
            this.entityType = entityType;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder preValue(final String preValue) {
            this.preValue = preValue;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder postValue(final String postValue) {
            this.postValue = postValue;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder checksum(final String checksum) {
            this.checksum = checksum;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder ipAddress(final String ipAddress) {
            this.ipAddress = ipAddress;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder entityId(final UUID entityId) {
            this.entityId = entityId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse.AuditLogResponseBuilder eventTimestamp(final Instant eventTimestamp) {
            this.eventTimestamp = eventTimestamp;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLogResponse build() {
            return new AuditLogResponse(this.logId, this.actorId, this.actorName, this.action, this.entityType, this.preValue, this.postValue, this.checksum, this.ipAddress, this.entityId, this.eventTimestamp);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "AuditLogResponse.AuditLogResponseBuilder(logId=" + this.logId + ", actorId=" + this.actorId + ", actorName=" + this.actorName + ", action=" + this.action + ", entityType=" + this.entityType + ", preValue=" + this.preValue + ", postValue=" + this.postValue + ", checksum=" + this.checksum + ", ipAddress=" + this.ipAddress + ", entityId=" + this.entityId + ", eventTimestamp=" + this.eventTimestamp + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static AuditLogResponse.AuditLogResponseBuilder builder() {
        return new AuditLogResponse.AuditLogResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Long getLogId() {
        return this.logId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getActorId() {
        return this.actorId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getActorName() {
        return this.actorName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getAction() {
        return this.action;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getEntityType() {
        return this.entityType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getPreValue() {
        return this.preValue;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getPostValue() {
        return this.postValue;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getChecksum() {
        return this.checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getIpAddress() {
        return this.ipAddress;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getEntityId() {
        return this.entityId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getEventTimestamp() {
        return this.eventTimestamp;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLogId(final Long logId) {
        this.logId = logId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActorId(final String actorId) {
        this.actorId = actorId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActorName(final String actorName) {
        this.actorName = actorName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAction(final String action) {
        this.action = action;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setEntityType(final String entityType) {
        this.entityType = entityType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPreValue(final String preValue) {
        this.preValue = preValue;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPostValue(final String postValue) {
        this.postValue = postValue;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setChecksum(final String checksum) {
        this.checksum = checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setIpAddress(final String ipAddress) {
        this.ipAddress = ipAddress;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setEntityId(final UUID entityId) {
        this.entityId = entityId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setEventTimestamp(final Instant eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof AuditLogResponse)) return false;
        final AuditLogResponse other = (AuditLogResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$logId = this.getLogId();
        final java.lang.Object other$logId = other.getLogId();
        if (this$logId == null ? other$logId != null : !this$logId.equals(other$logId)) return false;
        final java.lang.Object this$actorId = this.getActorId();
        final java.lang.Object other$actorId = other.getActorId();
        if (this$actorId == null ? other$actorId != null : !this$actorId.equals(other$actorId)) return false;
        final java.lang.Object this$actorName = this.getActorName();
        final java.lang.Object other$actorName = other.getActorName();
        if (this$actorName == null ? other$actorName != null : !this$actorName.equals(other$actorName)) return false;
        final java.lang.Object this$action = this.getAction();
        final java.lang.Object other$action = other.getAction();
        if (this$action == null ? other$action != null : !this$action.equals(other$action)) return false;
        final java.lang.Object this$entityType = this.getEntityType();
        final java.lang.Object other$entityType = other.getEntityType();
        if (this$entityType == null ? other$entityType != null : !this$entityType.equals(other$entityType)) return false;
        final java.lang.Object this$preValue = this.getPreValue();
        final java.lang.Object other$preValue = other.getPreValue();
        if (this$preValue == null ? other$preValue != null : !this$preValue.equals(other$preValue)) return false;
        final java.lang.Object this$postValue = this.getPostValue();
        final java.lang.Object other$postValue = other.getPostValue();
        if (this$postValue == null ? other$postValue != null : !this$postValue.equals(other$postValue)) return false;
        final java.lang.Object this$checksum = this.getChecksum();
        final java.lang.Object other$checksum = other.getChecksum();
        if (this$checksum == null ? other$checksum != null : !this$checksum.equals(other$checksum)) return false;
        final java.lang.Object this$ipAddress = this.getIpAddress();
        final java.lang.Object other$ipAddress = other.getIpAddress();
        if (this$ipAddress == null ? other$ipAddress != null : !this$ipAddress.equals(other$ipAddress)) return false;
        final java.lang.Object this$entityId = this.getEntityId();
        final java.lang.Object other$entityId = other.getEntityId();
        if (this$entityId == null ? other$entityId != null : !this$entityId.equals(other$entityId)) return false;
        final java.lang.Object this$eventTimestamp = this.getEventTimestamp();
        final java.lang.Object other$eventTimestamp = other.getEventTimestamp();
        if (this$eventTimestamp == null ? other$eventTimestamp != null : !this$eventTimestamp.equals(other$eventTimestamp)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof AuditLogResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $logId = this.getLogId();
        result = result * PRIME + ($logId == null ? 43 : $logId.hashCode());
        final java.lang.Object $actorId = this.getActorId();
        result = result * PRIME + ($actorId == null ? 43 : $actorId.hashCode());
        final java.lang.Object $actorName = this.getActorName();
        result = result * PRIME + ($actorName == null ? 43 : $actorName.hashCode());
        final java.lang.Object $action = this.getAction();
        result = result * PRIME + ($action == null ? 43 : $action.hashCode());
        final java.lang.Object $entityType = this.getEntityType();
        result = result * PRIME + ($entityType == null ? 43 : $entityType.hashCode());
        final java.lang.Object $preValue = this.getPreValue();
        result = result * PRIME + ($preValue == null ? 43 : $preValue.hashCode());
        final java.lang.Object $postValue = this.getPostValue();
        result = result * PRIME + ($postValue == null ? 43 : $postValue.hashCode());
        final java.lang.Object $checksum = this.getChecksum();
        result = result * PRIME + ($checksum == null ? 43 : $checksum.hashCode());
        final java.lang.Object $ipAddress = this.getIpAddress();
        result = result * PRIME + ($ipAddress == null ? 43 : $ipAddress.hashCode());
        final java.lang.Object $entityId = this.getEntityId();
        result = result * PRIME + ($entityId == null ? 43 : $entityId.hashCode());
        final java.lang.Object $eventTimestamp = this.getEventTimestamp();
        result = result * PRIME + ($eventTimestamp == null ? 43 : $eventTimestamp.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "AuditLogResponse(logId=" + this.getLogId() + ", actorId=" + this.getActorId() + ", actorName=" + this.getActorName() + ", action=" + this.getAction() + ", entityType=" + this.getEntityType() + ", preValue=" + this.getPreValue() + ", postValue=" + this.getPostValue() + ", checksum=" + this.getChecksum() + ", ipAddress=" + this.getIpAddress() + ", entityId=" + this.getEntityId() + ", eventTimestamp=" + this.getEventTimestamp() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AuditLogResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AuditLogResponse(final Long logId, final String actorId, final String actorName, final String action, final String entityType, final String preValue, final String postValue, final String checksum, final String ipAddress, final UUID entityId, final Instant eventTimestamp) {
        this.logId = logId;
        this.actorId = actorId;
        this.actorName = actorName;
        this.action = action;
        this.entityType = entityType;
        this.preValue = preValue;
        this.postValue = postValue;
        this.checksum = checksum;
        this.ipAddress = ipAddress;
        this.entityId = entityId;
        this.eventTimestamp = eventTimestamp;
    }
}
