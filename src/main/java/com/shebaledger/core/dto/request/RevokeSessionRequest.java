package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

public class RevokeSessionRequest {
    @NotBlank
    private String userId;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class RevokeSessionRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String userId;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        RevokeSessionRequestBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public RevokeSessionRequest.RevokeSessionRequestBuilder userId(final String userId) {
            this.userId = userId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public RevokeSessionRequest build() {
            return new RevokeSessionRequest(this.userId);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "RevokeSessionRequest.RevokeSessionRequestBuilder(userId=" + this.userId + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static RevokeSessionRequest.RevokeSessionRequestBuilder builder() {
        return new RevokeSessionRequest.RevokeSessionRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getUserId() {
        return this.userId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setUserId(final String userId) {
        this.userId = userId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof RevokeSessionRequest)) return false;
        final RevokeSessionRequest other = (RevokeSessionRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$userId = this.getUserId();
        final java.lang.Object other$userId = other.getUserId();
        if (this$userId == null ? other$userId != null : !this$userId.equals(other$userId)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof RevokeSessionRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $userId = this.getUserId();
        result = result * PRIME + ($userId == null ? 43 : $userId.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "RevokeSessionRequest(userId=" + this.getUserId() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public RevokeSessionRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public RevokeSessionRequest(final String userId) {
        this.userId = userId;
    }
}
