package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sync_records")
public class SyncRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID syncId;
    @Column(nullable = false, length = 40)
    private String triggerType; // MANUAL | AUTO | DEVICE_PUSH | SCHEDULED
    @Column(nullable = false)
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SyncStatus status;
    private Integer recordsSent;
    private Integer recordsReceived;
    private Integer conflictsDetected;
    private Integer errorsEncountered;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private VSLAGroup vslaGroup;
    @Column(length = 2000)
    private String errorDetail;
    @Column(length = 100)
    private String initiatorDevice;
    @CreationTimestamp
    private Instant createdAt;


    public enum SyncStatus {
        IN_PROGRESS, COMPLETED, FAILED, PARTIAL;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static SyncStatus $default$status() {
        return SyncStatus.IN_PROGRESS;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SyncRecordBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID syncId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String triggerType;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant startedAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant completedAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Long durationMs;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean status$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private SyncStatus status$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer recordsSent;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer recordsReceived;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer conflictsDetected;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Integer errorsEncountered;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private VSLAGroup vslaGroup;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String errorDetail;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String initiatorDevice;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SyncRecordBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder syncId(final UUID syncId) {
            this.syncId = syncId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder triggerType(final String triggerType) {
            this.triggerType = triggerType;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder startedAt(final Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder completedAt(final Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder durationMs(final Long durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder status(final SyncStatus status) {
            this.status$value = status;
            status$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder recordsSent(final Integer recordsSent) {
            this.recordsSent = recordsSent;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder recordsReceived(final Integer recordsReceived) {
            this.recordsReceived = recordsReceived;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder conflictsDetected(final Integer conflictsDetected) {
            this.conflictsDetected = conflictsDetected;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder errorsEncountered(final Integer errorsEncountered) {
            this.errorsEncountered = errorsEncountered;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder vslaGroup(final VSLAGroup vslaGroup) {
            this.vslaGroup = vslaGroup;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder errorDetail(final String errorDetail) {
            this.errorDetail = errorDetail;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder initiatorDevice(final String initiatorDevice) {
            this.initiatorDevice = initiatorDevice;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord.SyncRecordBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecord build() {
            SyncStatus status$value = this.status$value;
            if (!this.status$set) status$value = SyncRecord.$default$status();
            return new SyncRecord(this.syncId, this.triggerType, this.startedAt, this.completedAt, this.durationMs, status$value, this.recordsSent, this.recordsReceived, this.conflictsDetected, this.errorsEncountered, this.vslaGroup, this.errorDetail, this.initiatorDevice, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SyncRecord.SyncRecordBuilder(syncId=" + this.syncId + ", triggerType=" + this.triggerType + ", startedAt=" + this.startedAt + ", completedAt=" + this.completedAt + ", durationMs=" + this.durationMs + ", status$value=" + this.status$value + ", recordsSent=" + this.recordsSent + ", recordsReceived=" + this.recordsReceived + ", conflictsDetected=" + this.conflictsDetected + ", errorsEncountered=" + this.errorsEncountered + ", vslaGroup=" + this.vslaGroup + ", errorDetail=" + this.errorDetail + ", initiatorDevice=" + this.initiatorDevice + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SyncRecord.SyncRecordBuilder builder() {
        return new SyncRecord.SyncRecordBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getSyncId() {
        return this.syncId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getTriggerType() {
        return this.triggerType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getStartedAt() {
        return this.startedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCompletedAt() {
        return this.completedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Long getDurationMs() {
        return this.durationMs;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncStatus getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getRecordsSent() {
        return this.recordsSent;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getRecordsReceived() {
        return this.recordsReceived;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getConflictsDetected() {
        return this.conflictsDetected;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Integer getErrorsEncountered() {
        return this.errorsEncountered;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public VSLAGroup getVslaGroup() {
        return this.vslaGroup;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getErrorDetail() {
        return this.errorDetail;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getInitiatorDevice() {
        return this.initiatorDevice;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSyncId(final UUID syncId) {
        this.syncId = syncId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTriggerType(final String triggerType) {
        this.triggerType = triggerType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStartedAt(final Instant startedAt) {
        this.startedAt = startedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCompletedAt(final Instant completedAt) {
        this.completedAt = completedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDurationMs(final Long durationMs) {
        this.durationMs = durationMs;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final SyncStatus status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRecordsSent(final Integer recordsSent) {
        this.recordsSent = recordsSent;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setRecordsReceived(final Integer recordsReceived) {
        this.recordsReceived = recordsReceived;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setConflictsDetected(final Integer conflictsDetected) {
        this.conflictsDetected = conflictsDetected;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setErrorsEncountered(final Integer errorsEncountered) {
        this.errorsEncountered = errorsEncountered;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setVslaGroup(final VSLAGroup vslaGroup) {
        this.vslaGroup = vslaGroup;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setErrorDetail(final String errorDetail) {
        this.errorDetail = errorDetail;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setInitiatorDevice(final String initiatorDevice) {
        this.initiatorDevice = initiatorDevice;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncRecord() {
        this.status = SyncRecord.$default$status();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncRecord(final UUID syncId, final String triggerType, final Instant startedAt, final Instant completedAt, final Long durationMs, final SyncStatus status, final Integer recordsSent, final Integer recordsReceived, final Integer conflictsDetected, final Integer errorsEncountered, final VSLAGroup vslaGroup, final String errorDetail, final String initiatorDevice, final Instant createdAt) {
        this.syncId = syncId;
        this.triggerType = triggerType;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.durationMs = durationMs;
        this.status = status;
        this.recordsSent = recordsSent;
        this.recordsReceived = recordsReceived;
        this.conflictsDetected = conflictsDetected;
        this.errorsEncountered = errorsEncountered;
        this.vslaGroup = vslaGroup;
        this.errorDetail = errorDetail;
        this.initiatorDevice = initiatorDevice;
        this.createdAt = createdAt;
    }
}
