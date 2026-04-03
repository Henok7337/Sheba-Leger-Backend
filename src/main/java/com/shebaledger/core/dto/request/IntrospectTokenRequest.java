package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

public class IntrospectTokenRequest {
    @NotBlank
    private String token;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class IntrospectTokenRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String token;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        IntrospectTokenRequestBuilder() {
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public IntrospectTokenRequest.IntrospectTokenRequestBuilder token(final String token) {
            this.token = token;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public IntrospectTokenRequest build() {
            return new IntrospectTokenRequest(this.token);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "IntrospectTokenRequest.IntrospectTokenRequestBuilder(token=" + this.token + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static IntrospectTokenRequest.IntrospectTokenRequestBuilder builder() {
        return new IntrospectTokenRequest.IntrospectTokenRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getToken() {
        return this.token;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setToken(final String token) {
        this.token = token;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof IntrospectTokenRequest)) return false;
        final IntrospectTokenRequest other = (IntrospectTokenRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$token = this.getToken();
        final java.lang.Object other$token = other.getToken();
        if (this$token == null ? other$token != null : !this$token.equals(other$token)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof IntrospectTokenRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $token = this.getToken();
        result = result * PRIME + ($token == null ? 43 : $token.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "IntrospectTokenRequest(token=" + this.getToken() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public IntrospectTokenRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public IntrospectTokenRequest(final String token) {
        this.token = token;
    }
}
