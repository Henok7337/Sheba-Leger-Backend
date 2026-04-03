package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;

public class SyncStatusResponse {
    private Instant lastSyncAt;
    private String lastSyncStatus;
    private long pendingRecords;
    private boolean autoSyncEnabled;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SyncStatusResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant lastSyncAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String lastSyncStatus;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private long pendingRecords;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean autoSyncEnabled;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SyncStatusResponseBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncStatusResponse.SyncStatusResponseBuilder lastSyncAt(final Instant lastSyncAt) {
            this.lastSyncAt = lastSyncAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncStatusResponse.SyncStatusResponseBuilder lastSyncStatus(final String lastSyncStatus) {
            this.lastSyncStatus = lastSyncStatus;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncStatusResponse.SyncStatusResponseBuilder pendingRecords(final long pendingRecords) {
            this.pendingRecords = pendingRecords;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncStatusResponse.SyncStatusResponseBuilder autoSyncEnabled(final boolean autoSyncEnabled) {
            this.autoSyncEnabled = autoSyncEnabled;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SyncStatusResponse build() {
            return new SyncStatusResponse(this.lastSyncAt, this.lastSyncStatus, this.pendingRecords, this.autoSyncEnabled);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SyncStatusResponse.SyncStatusResponseBuilder(lastSyncAt=" + this.lastSyncAt + ", lastSyncStatus=" + this.lastSyncStatus + ", pendingRecords=" + this.pendingRecords + ", autoSyncEnabled=" + this.autoSyncEnabled + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SyncStatusResponse.SyncStatusResponseBuilder builder() {
        return new SyncStatusResponse.SyncStatusResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getLastSyncAt() {
        return this.lastSyncAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getLastSyncStatus() {
        return this.lastSyncStatus;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public long getPendingRecords() {
        return this.pendingRecords;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean isAutoSyncEnabled() {
        return this.autoSyncEnabled;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLastSyncAt(final Instant lastSyncAt) {
        this.lastSyncAt = lastSyncAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setLastSyncStatus(final String lastSyncStatus) {
        this.lastSyncStatus = lastSyncStatus;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPendingRecords(final long pendingRecords) {
        this.pendingRecords = pendingRecords;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAutoSyncEnabled(final boolean autoSyncEnabled) {
        this.autoSyncEnabled = autoSyncEnabled;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof SyncStatusResponse)) return false;
        final SyncStatusResponse other = (SyncStatusResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.getPendingRecords() != other.getPendingRecords()) return false;
        if (this.isAutoSyncEnabled() != other.isAutoSyncEnabled()) return false;
        final java.lang.Object this$lastSyncAt = this.getLastSyncAt();
        final java.lang.Object other$lastSyncAt = other.getLastSyncAt();
        if (this$lastSyncAt == null ? other$lastSyncAt != null : !this$lastSyncAt.equals(other$lastSyncAt)) return false;
        final java.lang.Object this$lastSyncStatus = this.getLastSyncStatus();
        final java.lang.Object other$lastSyncStatus = other.getLastSyncStatus();
        if (this$lastSyncStatus == null ? other$lastSyncStatus != null : !this$lastSyncStatus.equals(other$lastSyncStatus)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof SyncStatusResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final long $pendingRecords = this.getPendingRecords();
        result = result * PRIME + (int) ($pendingRecords >>> 32 ^ $pendingRecords);
        result = result * PRIME + (this.isAutoSyncEnabled() ? 79 : 97);
        final java.lang.Object $lastSyncAt = this.getLastSyncAt();
        result = result * PRIME + ($lastSyncAt == null ? 43 : $lastSyncAt.hashCode());
        final java.lang.Object $lastSyncStatus = this.getLastSyncStatus();
        result = result * PRIME + ($lastSyncStatus == null ? 43 : $lastSyncStatus.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "SyncStatusResponse(lastSyncAt=" + this.getLastSyncAt() + ", lastSyncStatus=" + this.getLastSyncStatus() + ", pendingRecords=" + this.getPendingRecords() + ", autoSyncEnabled=" + this.isAutoSyncEnabled() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncStatusResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SyncStatusResponse(final Instant lastSyncAt, final String lastSyncStatus, final long pendingRecords, final boolean autoSyncEnabled) {
        this.lastSyncAt = lastSyncAt;
        this.lastSyncStatus = lastSyncStatus;
        this.pendingRecords = pendingRecords;
        this.autoSyncEnabled = autoSyncEnabled;
    }
}
