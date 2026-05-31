package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;
@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_log_seq")
    @SequenceGenerator(name = "audit_log_seq", sequenceName = "audit_log_seq", allocationSize = 1)
    private Long logId;
    @Column(nullable = false, length = 200)
    private String actorId;
    @Column(length = 200)
    private String actorName;
    @Column(nullable = false, length = 100)
    private String action;
    @Column(nullable = false, length = 100)
    private String entityType;
    private UUID entityId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String preValue;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String postValue;
    @Column(length = 64)
    private String checksum;
    @Column(length = 50)
    private String ipAddress;
    @Column(length = 100)
    private String deviceId;
    @Column(nullable = false)
    private Instant eventTimestamp;
    @CreationTimestamp
    private Instant createdAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class AuditLogBuilder {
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
        private UUID entityId;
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
        private String deviceId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant eventTimestamp;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        AuditLogBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder logId(final Long logId) {
            this.logId = logId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder actorId(final String actorId) {
            this.actorId = actorId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder actorName(final String actorName) {
            this.actorName = actorName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder action(final String action) {
            this.action = action;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder entityType(final String entityType) {
            this.entityType = entityType;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder entityId(final UUID entityId) {
            this.entityId = entityId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder preValue(final String preValue) {
            this.preValue = preValue;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder postValue(final String postValue) {
            this.postValue = postValue;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder checksum(final String checksum) {
            this.checksum = checksum;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder ipAddress(final String ipAddress) {
            this.ipAddress = ipAddress;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder deviceId(final String deviceId) {
            this.deviceId = deviceId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder eventTimestamp(final Instant eventTimestamp) {
            this.eventTimestamp = eventTimestamp;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog.AuditLogBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public AuditLog build() {
            return new AuditLog(this.logId, this.actorId, this.actorName, this.action, this.entityType, this.entityId, this.preValue, this.postValue, this.checksum, this.ipAddress, this.deviceId, this.eventTimestamp, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "AuditLog.AuditLogBuilder(logId=" + this.logId + ", actorId=" + this.actorId + ", actorName=" + this.actorName + ", action=" + this.action + ", entityType=" + this.entityType + ", entityId=" + this.entityId + ", preValue=" + this.preValue + ", postValue=" + this.postValue + ", checksum=" + this.checksum + ", ipAddress=" + this.ipAddress + ", deviceId=" + this.deviceId + ", eventTimestamp=" + this.eventTimestamp + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static AuditLog.AuditLogBuilder builder() {
        return new AuditLog.AuditLogBuilder();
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
    public UUID getEntityId() {
        return this.entityId;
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
    public String getDeviceId() {
        return this.deviceId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getEventTimestamp() {
        return this.eventTimestamp;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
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
    public void setEntityId(final UUID entityId) {
        this.entityId = entityId;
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
    public void setDeviceId(final String deviceId) {
        this.deviceId = deviceId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setEventTimestamp(final Instant eventTimestamp) {
        this.eventTimestamp = eventTimestamp;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AuditLog() {
    }
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AuditLog(final Long logId, final String actorId, final String actorName, final String action, final String entityType, final UUID entityId, final String preValue, final String postValue, final String checksum, final String ipAddress, final String deviceId, final Instant eventTimestamp, final Instant createdAt) {
        this.logId = logId;
        this.actorId = actorId;
        this.actorName = actorName;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.preValue = preValue;
        this.postValue = postValue;
        this.checksum = checksum;
        this.ipAddress = ipAddress;
        this.deviceId = deviceId;
        this.eventTimestamp = eventTimestamp;
        this.createdAt = createdAt;
    }
}
