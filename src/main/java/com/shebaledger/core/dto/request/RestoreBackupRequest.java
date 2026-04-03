package com.shebaledger.core.dto.request;

import lombok.*;

public class RestoreBackupRequest {
    private boolean dropExistingData = false;
    private String confirmationToken;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class RestoreBackupRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean dropExistingData;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String confirmationToken;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        RestoreBackupRequestBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public RestoreBackupRequest.RestoreBackupRequestBuilder dropExistingData(final boolean dropExistingData) {
            this.dropExistingData = dropExistingData;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public RestoreBackupRequest.RestoreBackupRequestBuilder confirmationToken(final String confirmationToken) {
            this.confirmationToken = confirmationToken;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public RestoreBackupRequest build() {
            return new RestoreBackupRequest(this.dropExistingData, this.confirmationToken);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "RestoreBackupRequest.RestoreBackupRequestBuilder(dropExistingData=" + this.dropExistingData + ", confirmationToken=" + this.confirmationToken + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static RestoreBackupRequest.RestoreBackupRequestBuilder builder() {
        return new RestoreBackupRequest.RestoreBackupRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean isDropExistingData() {
        return this.dropExistingData;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getConfirmationToken() {
        return this.confirmationToken;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDropExistingData(final boolean dropExistingData) {
        this.dropExistingData = dropExistingData;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setConfirmationToken(final String confirmationToken) {
        this.confirmationToken = confirmationToken;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof RestoreBackupRequest)) return false;
        final RestoreBackupRequest other = (RestoreBackupRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.isDropExistingData() != other.isDropExistingData()) return false;
        final java.lang.Object this$confirmationToken = this.getConfirmationToken();
        final java.lang.Object other$confirmationToken = other.getConfirmationToken();
        if (this$confirmationToken == null ? other$confirmationToken != null : !this$confirmationToken.equals(other$confirmationToken)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof RestoreBackupRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        result = result * PRIME + (this.isDropExistingData() ? 79 : 97);
        final java.lang.Object $confirmationToken = this.getConfirmationToken();
        result = result * PRIME + ($confirmationToken == null ? 43 : $confirmationToken.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "RestoreBackupRequest(dropExistingData=" + this.isDropExistingData() + ", confirmationToken=" + this.getConfirmationToken() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public RestoreBackupRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public RestoreBackupRequest(final boolean dropExistingData, final String confirmationToken) {
        this.dropExistingData = dropExistingData;
        this.confirmationToken = confirmationToken;
    }
}
