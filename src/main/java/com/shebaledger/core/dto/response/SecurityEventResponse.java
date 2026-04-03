package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class SecurityEventResponse {
    private Long logId;
    private String actorId;
    private String action;
    private String entityType;
    private String ipAddress;
    private UUID entityId;
    private Instant eventTimestamp;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SecurityEventResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Long logId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String actorId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String action;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String entityType;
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
        SecurityEventResponseBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder logId(final Long logId) {
            this.logId = logId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder actorId(final String actorId) {
            this.actorId = actorId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder action(final String action) {
            this.action = action;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder entityType(final String entityType) {
            this.entityType = entityType;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder ipAddress(final String ipAddress) {
            this.ipAddress = ipAddress;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder entityId(final UUID entityId) {
            this.entityId = entityId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse.SecurityEventResponseBuilder eventTimestamp(final Instant eventTimestamp) {
            this.eventTimestamp = eventTimestamp;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SecurityEventResponse build() {
            return new SecurityEventResponse(this.logId, this.actorId, this.action, this.entityType, this.ipAddress, this.entityId, this.eventTimestamp);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SecurityEventResponse.SecurityEventResponseBuilder(logId=" + this.logId + ", actorId=" + this.actorId + ", action=" + this.action + ", entityType=" + this.entityType + ", ipAddress=" + this.ipAddress + ", entityId=" + this.entityId + ", eventTimestamp=" + this.eventTimestamp + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SecurityEventResponse.SecurityEventResponseBuilder builder() {
        return new SecurityEventResponse.SecurityEventResponseBuilder();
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
        if (!(o instanceof SecurityEventResponse)) return false;
        final SecurityEventResponse other = (SecurityEventResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$logId = this.getLogId();
        final java.lang.Object other$logId = other.getLogId();
        if (this$logId == null ? other$logId != null : !this$logId.equals(other$logId)) return false;
        final java.lang.Object this$actorId = this.getActorId();
        final java.lang.Object other$actorId = other.getActorId();
        if (this$actorId == null ? other$actorId != null : !this$actorId.equals(other$actorId)) return false;
        final java.lang.Object this$action = this.getAction();
        final java.lang.Object other$action = other.getAction();
        if (this$action == null ? other$action != null : !this$action.equals(other$action)) return false;
        final java.lang.Object this$entityType = this.getEntityType();
        final java.lang.Object other$entityType = other.getEntityType();
        if (this$entityType == null ? other$entityType != null : !this$entityType.equals(other$entityType)) return false;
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
        return other instanceof SecurityEventResponse;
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
        final java.lang.Object $action = this.getAction();
        result = result * PRIME + ($action == null ? 43 : $action.hashCode());
        final java.lang.Object $entityType = this.getEntityType();
        result = result * PRIME + ($entityType == null ? 43 : $entityType.hashCode());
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
        return "SecurityEventResponse(logId=" + this.getLogId() + ", actorId=" + this.getActorId() + ", action=" + this.getAction() + ", entityType=" + this.getEntityType() + ", ipAddress=" + this.getIpAddress() + ", entityId=" + this.getEntityId() + ", eventTimestamp=" + this.getEventTimestamp() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SecurityEventResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SecurityEventResponse(final Long logId, final String actorId, final String action, final String entityType, final String ipAddress, final UUID entityId, final Instant eventTimestamp) {
        this.logId = logId;
        this.actorId = actorId;
        this.action = action;
        this.entityType = entityType;
        this.ipAddress = ipAddress;
        this.entityId = entityId;
        this.eventTimestamp = eventTimestamp;
    }
}
