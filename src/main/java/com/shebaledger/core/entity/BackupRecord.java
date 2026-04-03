package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "backup_records")
public class BackupRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID backupId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupType type;
    @Column(nullable = false)
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BackupStatus status;
    private Long sizeBytes;
    @Column(length = 500)
    private String storageLocation;
    @Column(length = 200)
    private String label;
    @Column(length = 2000)
    private String errorDetail;
    @Column(length = 64)
    private String checksum;
    @CreationTimestamp
    private Instant createdAt;


    public enum BackupType {
        MANUAL, AUTOMATIC;
    }


    public enum BackupStatus {
        IN_PROGRESS, COMPLETED, FAILED, RESTORING, RESTORED;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static BackupStatus $default$status() {
        return BackupStatus.IN_PROGRESS;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class BackupRecordBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID backupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private BackupType type;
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
        private BackupStatus status$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Long sizeBytes;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String storageLocation;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String label;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String errorDetail;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String checksum;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        BackupRecordBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder backupId(final UUID backupId) {
            this.backupId = backupId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder type(final BackupType type) {
            this.type = type;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder startedAt(final Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder completedAt(final Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder durationMs(final Long durationMs) {
            this.durationMs = durationMs;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder status(final BackupStatus status) {
            this.status$value = status;
            status$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder sizeBytes(final Long sizeBytes) {
            this.sizeBytes = sizeBytes;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder storageLocation(final String storageLocation) {
            this.storageLocation = storageLocation;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder label(final String label) {
            this.label = label;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder errorDetail(final String errorDetail) {
            this.errorDetail = errorDetail;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder checksum(final String checksum) {
            this.checksum = checksum;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord.BackupRecordBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecord build() {
            BackupStatus status$value = this.status$value;
            if (!this.status$set) status$value = BackupRecord.$default$status();
            return new BackupRecord(this.backupId, this.type, this.startedAt, this.completedAt, this.durationMs, status$value, this.sizeBytes, this.storageLocation, this.label, this.errorDetail, this.checksum, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "BackupRecord.BackupRecordBuilder(backupId=" + this.backupId + ", type=" + this.type + ", startedAt=" + this.startedAt + ", completedAt=" + this.completedAt + ", durationMs=" + this.durationMs + ", status$value=" + this.status$value + ", sizeBytes=" + this.sizeBytes + ", storageLocation=" + this.storageLocation + ", label=" + this.label + ", errorDetail=" + this.errorDetail + ", checksum=" + this.checksum + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static BackupRecord.BackupRecordBuilder builder() {
        return new BackupRecord.BackupRecordBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getBackupId() {
        return this.backupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BackupType getType() {
        return this.type;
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
    public BackupStatus getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Long getSizeBytes() {
        return this.sizeBytes;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getStorageLocation() {
        return this.storageLocation;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getLabel() {
        return this.label;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getErrorDetail() {
        return this.errorDetail;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getChecksum() {
        return this.checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setBackupId(final UUID backupId) {
        this.backupId = backupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setType(final BackupType type) {
        this.type = type;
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
    public void setStatus(final BackupStatus status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSizeBytes(final Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStorageLocation(final String storageLocation) {
        this.storageLocation = storageLocation;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLabel(final String label) {
        this.label = label;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setErrorDetail(final String errorDetail) {
        this.errorDetail = errorDetail;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setChecksum(final String checksum) {
        this.checksum = checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BackupRecord() {
        this.status = BackupRecord.$default$status();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BackupRecord(final UUID backupId, final BackupType type, final Instant startedAt, final Instant completedAt, final Long durationMs, final BackupStatus status, final Long sizeBytes, final String storageLocation, final String label, final String errorDetail, final String checksum, final Instant createdAt) {
        this.backupId = backupId;
        this.type = type;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.durationMs = durationMs;
        this.status = status;
        this.sizeBytes = sizeBytes;
        this.storageLocation = storageLocation;
        this.label = label;
        this.errorDetail = errorDetail;
        this.checksum = checksum;
        this.createdAt = createdAt;
    }
}
