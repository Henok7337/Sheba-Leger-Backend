package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class BackupRecordResponse {
    private UUID backupId;
    private String type;
    private String status;
    private String label;
    private String location;
    private String storageLocation;
    private String checksum;
    private String errorDetail;
    private Instant timestamp;
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    private Long sizeBytes;
    private String sizeDisplay;
    private String durationDisplay;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class BackupRecordResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID backupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String type;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String status;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String label;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String storageLocation;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String checksum;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String errorDetail;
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
        private Long sizeBytes;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String sizeDisplay;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String durationDisplay;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        BackupRecordResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder backupId(final UUID backupId) {
            this.backupId = backupId;
            return this;
        }

        
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder type(final String type) {
            this.type = type;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder status(final String status) {
            this.status = status;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder label(final String label) {
            this.label = label;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder storageLocation(final String storageLocation) {
            this.storageLocation = storageLocation;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder checksum(final String checksum) {
            this.checksum = checksum;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder errorDetail(final String errorDetail) {
            this.errorDetail = errorDetail;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder startedAt(final Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder completedAt(final Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder durationMs(final Long durationMs) {
            this.durationMs = durationMs;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder sizeBytes(final Long sizeBytes) {
            this.sizeBytes = sizeBytes;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder sizeDisplay(final String sizeDisplay) {
            this.sizeDisplay = sizeDisplay;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse.BackupRecordResponseBuilder durationDisplay(final String durationDisplay) {
            this.durationDisplay = durationDisplay;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public BackupRecordResponse build() {
            BackupRecordResponse r = new BackupRecordResponse(this.backupId, this.type, this.status, this.label, this.storageLocation, this.checksum, this.errorDetail, this.startedAt, this.completedAt, this.durationMs, this.sizeBytes);
            r.setSizeDisplay(this.sizeDisplay);
            r.setDurationDisplay(this.durationDisplay);
            return r;
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "BackupRecordResponse.BackupRecordResponseBuilder(backupId=" + this.backupId + ", type=" + this.type + ", status=" + this.status + ", label=" + this.label + ", storageLocation=" + this.storageLocation + ", checksum=" + this.checksum + ", errorDetail=" + this.errorDetail + ", startedAt=" + this.startedAt + ", completedAt=" + this.completedAt + ", durationMs=" + this.durationMs + ", sizeBytes=" + this.sizeBytes + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static BackupRecordResponse.BackupRecordResponseBuilder builder() {
        return new BackupRecordResponse.BackupRecordResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getBackupId() {
        return this.backupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getType() {
        return this.type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getLabel() {
        return this.label;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getLocation() {
        return this.location;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getStorageLocation() {
        return this.storageLocation;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getChecksum() {
        return this.checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getErrorDetail() {
        return this.errorDetail;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getTimestamp() {
        return this.timestamp;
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
    public Long getSizeBytes() {
        return this.sizeBytes;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getSizeDisplay() {
        return this.sizeDisplay;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDurationDisplay() {
        return this.durationDisplay;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setBackupId(final UUID backupId) {
        this.backupId = backupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setType(final String type) {
        this.type = type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final String status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLabel(final String label) {
        this.label = label;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLocation(final String location) {
        this.location = location;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStorageLocation(final String storageLocation) {
        this.storageLocation = storageLocation;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setChecksum(final String checksum) {
        this.checksum = checksum;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setErrorDetail(final String errorDetail) {
        this.errorDetail = errorDetail;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTimestamp(final Instant timestamp) {
        this.timestamp = timestamp;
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
    public void setSizeBytes(final Long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSizeDisplay(final String sizeDisplay) {
        this.sizeDisplay = sizeDisplay;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDurationDisplay(final String durationDisplay) {
        this.durationDisplay = durationDisplay;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof BackupRecordResponse)) return false;
        final BackupRecordResponse other = (BackupRecordResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$durationMs = this.getDurationMs();
        final java.lang.Object other$durationMs = other.getDurationMs();
        if (this$durationMs == null ? other$durationMs != null : !this$durationMs.equals(other$durationMs)) return false;
        final java.lang.Object this$sizeBytes = this.getSizeBytes();
        final java.lang.Object other$sizeBytes = other.getSizeBytes();
        if (this$sizeBytes == null ? other$sizeBytes != null : !this$sizeBytes.equals(other$sizeBytes)) return false;
        final java.lang.Object this$backupId = this.getBackupId();
        final java.lang.Object other$backupId = other.getBackupId();
        if (this$backupId == null ? other$backupId != null : !this$backupId.equals(other$backupId)) return false;
        final java.lang.Object this$type = this.getType();
        final java.lang.Object other$type = other.getType();
        if (this$type == null ? other$type != null : !this$type.equals(other$type)) return false;
        final java.lang.Object this$status = this.getStatus();
        final java.lang.Object other$status = other.getStatus();
        if (this$status == null ? other$status != null : !this$status.equals(other$status)) return false;
        final java.lang.Object this$label = this.getLabel();
        final java.lang.Object other$label = other.getLabel();
        if (this$label == null ? other$label != null : !this$label.equals(other$label)) return false;
        final java.lang.Object this$storageLocation = this.getStorageLocation();
        final java.lang.Object other$storageLocation = other.getStorageLocation();
        if (this$storageLocation == null ? other$storageLocation != null : !this$storageLocation.equals(other$storageLocation)) return false;
        final java.lang.Object this$checksum = this.getChecksum();
        final java.lang.Object other$checksum = other.getChecksum();
        if (this$checksum == null ? other$checksum != null : !this$checksum.equals(other$checksum)) return false;
        final java.lang.Object this$errorDetail = this.getErrorDetail();
        final java.lang.Object other$errorDetail = other.getErrorDetail();
        if (this$errorDetail == null ? other$errorDetail != null : !this$errorDetail.equals(other$errorDetail)) return false;
        final java.lang.Object this$startedAt = this.getStartedAt();
        final java.lang.Object other$startedAt = other.getStartedAt();
        if (this$startedAt == null ? other$startedAt != null : !this$startedAt.equals(other$startedAt)) return false;
        final java.lang.Object this$completedAt = this.getCompletedAt();
        final java.lang.Object other$completedAt = other.getCompletedAt();
        if (this$completedAt == null ? other$completedAt != null : !this$completedAt.equals(other$completedAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof BackupRecordResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $durationMs = this.getDurationMs();
        result = result * PRIME + ($durationMs == null ? 43 : $durationMs.hashCode());
        final java.lang.Object $sizeBytes = this.getSizeBytes();
        result = result * PRIME + ($sizeBytes == null ? 43 : $sizeBytes.hashCode());
        final java.lang.Object $backupId = this.getBackupId();
        result = result * PRIME + ($backupId == null ? 43 : $backupId.hashCode());
        final java.lang.Object $type = this.getType();
        result = result * PRIME + ($type == null ? 43 : $type.hashCode());
        final java.lang.Object $status = this.getStatus();
        result = result * PRIME + ($status == null ? 43 : $status.hashCode());
        final java.lang.Object $label = this.getLabel();
        result = result * PRIME + ($label == null ? 43 : $label.hashCode());
        final java.lang.Object $storageLocation = this.getStorageLocation();
        result = result * PRIME + ($storageLocation == null ? 43 : $storageLocation.hashCode());
        final java.lang.Object $checksum = this.getChecksum();
        result = result * PRIME + ($checksum == null ? 43 : $checksum.hashCode());
        final java.lang.Object $errorDetail = this.getErrorDetail();
        result = result * PRIME + ($errorDetail == null ? 43 : $errorDetail.hashCode());
        final java.lang.Object $startedAt = this.getStartedAt();
        result = result * PRIME + ($startedAt == null ? 43 : $startedAt.hashCode());
        final java.lang.Object $completedAt = this.getCompletedAt();
        result = result * PRIME + ($completedAt == null ? 43 : $completedAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "BackupRecordResponse(backupId=" + this.getBackupId() + ", type=" + this.getType() + ", status=" + this.getStatus() + ", label=" + this.getLabel() + ", storageLocation=" + this.getStorageLocation() + ", checksum=" + this.getChecksum() + ", errorDetail=" + this.getErrorDetail() + ", startedAt=" + this.getStartedAt() + ", completedAt=" + this.getCompletedAt() + ", durationMs=" + this.getDurationMs() + ", sizeBytes=" + this.getSizeBytes() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BackupRecordResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public BackupRecordResponse(final UUID backupId, final String type, final String status, final String label, final String storageLocation, final String checksum, final String errorDetail, final Instant startedAt, final Instant completedAt, final Long durationMs, final Long sizeBytes) {
        this.backupId = backupId;
        this.type = type;
        this.status = status;
        this.label = label;
        this.storageLocation = storageLocation;
        this.checksum = checksum;
        this.errorDetail = errorDetail;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.durationMs = durationMs;
        this.sizeBytes = sizeBytes;
    }
}
