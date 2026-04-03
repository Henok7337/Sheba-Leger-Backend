package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class SyncRecordResponse {
    private UUID syncId;
    private UUID groupId;
    private String triggerType;
    private String status;
    private String groupName;
    private String initiatorDevice;
    private Instant startedAt;
    private Instant completedAt;
    private Long durationMs;
    private Integer recordsSent;
    private Integer recordsReceived;
    private Integer conflictsDetected;
    private Integer errorsEncountered;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SyncRecordResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID syncId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID groupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String triggerType;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String status;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String groupName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String initiatorDevice;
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
        SyncRecordResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder syncId(final UUID syncId) {
            this.syncId = syncId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder groupId(final UUID groupId) {
            this.groupId = groupId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder triggerType(final String triggerType) {
            this.triggerType = triggerType;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder status(final String status) {
            this.status = status;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder groupName(final String groupName) {
            this.groupName = groupName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder initiatorDevice(final String initiatorDevice) {
            this.initiatorDevice = initiatorDevice;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder startedAt(final Instant startedAt) {
            this.startedAt = startedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder completedAt(final Instant completedAt) {
            this.completedAt = completedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder durationMs(final Long durationMs) {
            this.durationMs = durationMs;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder recordsSent(final Integer recordsSent) {
            this.recordsSent = recordsSent;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder recordsReceived(final Integer recordsReceived) {
            this.recordsReceived = recordsReceived;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder conflictsDetected(final Integer conflictsDetected) {
            this.conflictsDetected = conflictsDetected;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse.SyncRecordResponseBuilder errorsEncountered(final Integer errorsEncountered) {
            this.errorsEncountered = errorsEncountered;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncRecordResponse build() {
            return new SyncRecordResponse(this.syncId, this.groupId, this.triggerType, this.status, this.groupName, this.initiatorDevice, this.startedAt, this.completedAt, this.durationMs, this.recordsSent, this.recordsReceived, this.conflictsDetected, this.errorsEncountered);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SyncRecordResponse.SyncRecordResponseBuilder(syncId=" + this.syncId + ", groupId=" + this.groupId + ", triggerType=" + this.triggerType + ", status=" + this.status + ", groupName=" + this.groupName + ", initiatorDevice=" + this.initiatorDevice + ", startedAt=" + this.startedAt + ", completedAt=" + this.completedAt + ", durationMs=" + this.durationMs + ", recordsSent=" + this.recordsSent + ", recordsReceived=" + this.recordsReceived + ", conflictsDetected=" + this.conflictsDetected + ", errorsEncountered=" + this.errorsEncountered + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SyncRecordResponse.SyncRecordResponseBuilder builder() {
        return new SyncRecordResponse.SyncRecordResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getSyncId() {
        return this.syncId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getGroupId() {
        return this.groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getTriggerType() {
        return this.triggerType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getStatus() {
        return this.status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getGroupName() {
        return this.groupName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getInitiatorDevice() {
        return this.initiatorDevice;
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
    public void setSyncId(final UUID syncId) {
        this.syncId = syncId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupId(final UUID groupId) {
        this.groupId = groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTriggerType(final String triggerType) {
        this.triggerType = triggerType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setStatus(final String status) {
        this.status = status;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupName(final String groupName) {
        this.groupName = groupName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setInitiatorDevice(final String initiatorDevice) {
        this.initiatorDevice = initiatorDevice;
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

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof SyncRecordResponse)) return false;
        final SyncRecordResponse other = (SyncRecordResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$durationMs = this.getDurationMs();
        final java.lang.Object other$durationMs = other.getDurationMs();
        if (this$durationMs == null ? other$durationMs != null : !this$durationMs.equals(other$durationMs)) return false;
        final java.lang.Object this$recordsSent = this.getRecordsSent();
        final java.lang.Object other$recordsSent = other.getRecordsSent();
        if (this$recordsSent == null ? other$recordsSent != null : !this$recordsSent.equals(other$recordsSent)) return false;
        final java.lang.Object this$recordsReceived = this.getRecordsReceived();
        final java.lang.Object other$recordsReceived = other.getRecordsReceived();
        if (this$recordsReceived == null ? other$recordsReceived != null : !this$recordsReceived.equals(other$recordsReceived)) return false;
        final java.lang.Object this$conflictsDetected = this.getConflictsDetected();
        final java.lang.Object other$conflictsDetected = other.getConflictsDetected();
        if (this$conflictsDetected == null ? other$conflictsDetected != null : !this$conflictsDetected.equals(other$conflictsDetected)) return false;
        final java.lang.Object this$errorsEncountered = this.getErrorsEncountered();
        final java.lang.Object other$errorsEncountered = other.getErrorsEncountered();
        if (this$errorsEncountered == null ? other$errorsEncountered != null : !this$errorsEncountered.equals(other$errorsEncountered)) return false;
        final java.lang.Object this$syncId = this.getSyncId();
        final java.lang.Object other$syncId = other.getSyncId();
        if (this$syncId == null ? other$syncId != null : !this$syncId.equals(other$syncId)) return false;
        final java.lang.Object this$groupId = this.getGroupId();
        final java.lang.Object other$groupId = other.getGroupId();
        if (this$groupId == null ? other$groupId != null : !this$groupId.equals(other$groupId)) return false;
        final java.lang.Object this$triggerType = this.getTriggerType();
        final java.lang.Object other$triggerType = other.getTriggerType();
        if (this$triggerType == null ? other$triggerType != null : !this$triggerType.equals(other$triggerType)) return false;
        final java.lang.Object this$status = this.getStatus();
        final java.lang.Object other$status = other.getStatus();
        if (this$status == null ? other$status != null : !this$status.equals(other$status)) return false;
        final java.lang.Object this$groupName = this.getGroupName();
        final java.lang.Object other$groupName = other.getGroupName();
        if (this$groupName == null ? other$groupName != null : !this$groupName.equals(other$groupName)) return false;
        final java.lang.Object this$initiatorDevice = this.getInitiatorDevice();
        final java.lang.Object other$initiatorDevice = other.getInitiatorDevice();
        if (this$initiatorDevice == null ? other$initiatorDevice != null : !this$initiatorDevice.equals(other$initiatorDevice)) return false;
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
        return other instanceof SyncRecordResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $durationMs = this.getDurationMs();
        result = result * PRIME + ($durationMs == null ? 43 : $durationMs.hashCode());
        final java.lang.Object $recordsSent = this.getRecordsSent();
        result = result * PRIME + ($recordsSent == null ? 43 : $recordsSent.hashCode());
        final java.lang.Object $recordsReceived = this.getRecordsReceived();
        result = result * PRIME + ($recordsReceived == null ? 43 : $recordsReceived.hashCode());
        final java.lang.Object $conflictsDetected = this.getConflictsDetected();
        result = result * PRIME + ($conflictsDetected == null ? 43 : $conflictsDetected.hashCode());
        final java.lang.Object $errorsEncountered = this.getErrorsEncountered();
        result = result * PRIME + ($errorsEncountered == null ? 43 : $errorsEncountered.hashCode());
        final java.lang.Object $syncId = this.getSyncId();
        result = result * PRIME + ($syncId == null ? 43 : $syncId.hashCode());
        final java.lang.Object $groupId = this.getGroupId();
        result = result * PRIME + ($groupId == null ? 43 : $groupId.hashCode());
        final java.lang.Object $triggerType = this.getTriggerType();
        result = result * PRIME + ($triggerType == null ? 43 : $triggerType.hashCode());
        final java.lang.Object $status = this.getStatus();
        result = result * PRIME + ($status == null ? 43 : $status.hashCode());
        final java.lang.Object $groupName = this.getGroupName();
        result = result * PRIME + ($groupName == null ? 43 : $groupName.hashCode());
        final java.lang.Object $initiatorDevice = this.getInitiatorDevice();
        result = result * PRIME + ($initiatorDevice == null ? 43 : $initiatorDevice.hashCode());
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
        return "SyncRecordResponse(syncId=" + this.getSyncId() + ", groupId=" + this.getGroupId() + ", triggerType=" + this.getTriggerType() + ", status=" + this.getStatus() + ", groupName=" + this.getGroupName() + ", initiatorDevice=" + this.getInitiatorDevice() + ", startedAt=" + this.getStartedAt() + ", completedAt=" + this.getCompletedAt() + ", durationMs=" + this.getDurationMs() + ", recordsSent=" + this.getRecordsSent() + ", recordsReceived=" + this.getRecordsReceived() + ", conflictsDetected=" + this.getConflictsDetected() + ", errorsEncountered=" + this.getErrorsEncountered() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncRecordResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncRecordResponse(final UUID syncId, final UUID groupId, final String triggerType, final String status, final String groupName, final String initiatorDevice, final Instant startedAt, final Instant completedAt, final Long durationMs, final Integer recordsSent, final Integer recordsReceived, final Integer conflictsDetected, final Integer errorsEncountered) {
        this.syncId = syncId;
        this.groupId = groupId;
        this.triggerType = triggerType;
        this.status = status;
        this.groupName = groupName;
        this.initiatorDevice = initiatorDevice;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
        this.durationMs = durationMs;
        this.recordsSent = recordsSent;
        this.recordsReceived = recordsReceived;
        this.conflictsDetected = conflictsDetected;
        this.errorsEncountered = errorsEncountered;
    }
}
