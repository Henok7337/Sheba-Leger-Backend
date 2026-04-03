package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.util.UUID;

public class ManualSyncRequest {
    private UUID groupId;
    @NotBlank
    private String deviceId;
    private String notes;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class ManualSyncRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID groupId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String deviceId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String notes;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        ManualSyncRequestBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ManualSyncRequest.ManualSyncRequestBuilder groupId(final UUID groupId) {
            this.groupId = groupId;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ManualSyncRequest.ManualSyncRequestBuilder deviceId(final String deviceId) {
            this.deviceId = deviceId;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ManualSyncRequest.ManualSyncRequestBuilder notes(final String notes) {
            this.notes = notes;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public ManualSyncRequest build() {
            return new ManualSyncRequest(this.groupId, this.deviceId, this.notes);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "ManualSyncRequest.ManualSyncRequestBuilder(groupId=" + this.groupId + ", deviceId=" + this.deviceId + ", notes=" + this.notes + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static ManualSyncRequest.ManualSyncRequestBuilder builder() {
        return new ManualSyncRequest.ManualSyncRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getGroupId() {
        return this.groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDeviceId() {
        return this.deviceId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getNotes() {
        return this.notes;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroupId(final UUID groupId) {
        this.groupId = groupId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDeviceId(final String deviceId) {
        this.deviceId = deviceId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setNotes(final String notes) {
        this.notes = notes;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof ManualSyncRequest)) return false;
        final ManualSyncRequest other = (ManualSyncRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$groupId = this.getGroupId();
        final java.lang.Object other$groupId = other.getGroupId();
        if (this$groupId == null ? other$groupId != null : !this$groupId.equals(other$groupId)) return false;
        final java.lang.Object this$deviceId = this.getDeviceId();
        final java.lang.Object other$deviceId = other.getDeviceId();
        if (this$deviceId == null ? other$deviceId != null : !this$deviceId.equals(other$deviceId)) return false;
        final java.lang.Object this$notes = this.getNotes();
        final java.lang.Object other$notes = other.getNotes();
        if (this$notes == null ? other$notes != null : !this$notes.equals(other$notes)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof ManualSyncRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $groupId = this.getGroupId();
        result = result * PRIME + ($groupId == null ? 43 : $groupId.hashCode());
        final java.lang.Object $deviceId = this.getDeviceId();
        result = result * PRIME + ($deviceId == null ? 43 : $deviceId.hashCode());
        final java.lang.Object $notes = this.getNotes();
        result = result * PRIME + ($notes == null ? 43 : $notes.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "ManualSyncRequest(groupId=" + this.getGroupId() + ", deviceId=" + this.getDeviceId() + ", notes=" + this.getNotes() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ManualSyncRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public ManualSyncRequest(final UUID groupId, final String deviceId, final String notes) {
        this.groupId = groupId;
        this.deviceId = deviceId;
        this.notes = notes;
    }
}
