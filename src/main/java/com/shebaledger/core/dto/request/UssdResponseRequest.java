package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

public class UssdResponseRequest {
    @NotBlank
    private String sessionId;
    @NotBlank
    private String serviceCode;
    @NotBlank
    private String phoneNumber;
    private String text;
    private String networkCode;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class UssdResponseRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String sessionId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String serviceCode;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String phoneNumber;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String text;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String networkCode;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        UssdResponseRequestBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdResponseRequest.UssdResponseRequestBuilder sessionId(final String sessionId) {
            this.sessionId = sessionId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdResponseRequest.UssdResponseRequestBuilder serviceCode(final String serviceCode) {
            this.serviceCode = serviceCode;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdResponseRequest.UssdResponseRequestBuilder phoneNumber(final String phoneNumber) {
            this.phoneNumber = phoneNumber;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdResponseRequest.UssdResponseRequestBuilder text(final String text) {
            this.text = text;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdResponseRequest.UssdResponseRequestBuilder networkCode(final String networkCode) {
            this.networkCode = networkCode;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public UssdResponseRequest build() {
            return new UssdResponseRequest(this.sessionId, this.serviceCode, this.phoneNumber, this.text, this.networkCode);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "UssdResponseRequest.UssdResponseRequestBuilder(sessionId=" + this.sessionId + ", serviceCode=" + this.serviceCode + ", phoneNumber=" + this.phoneNumber + ", text=" + this.text + ", networkCode=" + this.networkCode + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static UssdResponseRequest.UssdResponseRequestBuilder builder() {
        return new UssdResponseRequest.UssdResponseRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getSessionId() {
        return this.sessionId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getServiceCode() {
        return this.serviceCode;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getPhoneNumber() {
        return this.phoneNumber;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getText() {
        return this.text;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getNetworkCode() {
        return this.networkCode;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSessionId(final String sessionId) {
        this.sessionId = sessionId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setServiceCode(final String serviceCode) {
        this.serviceCode = serviceCode;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPhoneNumber(final String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setText(final String text) {
        this.text = text;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setNetworkCode(final String networkCode) {
        this.networkCode = networkCode;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof UssdResponseRequest)) return false;
        final UssdResponseRequest other = (UssdResponseRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$sessionId = this.getSessionId();
        final java.lang.Object other$sessionId = other.getSessionId();
        if (this$sessionId == null ? other$sessionId != null : !this$sessionId.equals(other$sessionId)) return false;
        final java.lang.Object this$serviceCode = this.getServiceCode();
        final java.lang.Object other$serviceCode = other.getServiceCode();
        if (this$serviceCode == null ? other$serviceCode != null : !this$serviceCode.equals(other$serviceCode)) return false;
        final java.lang.Object this$phoneNumber = this.getPhoneNumber();
        final java.lang.Object other$phoneNumber = other.getPhoneNumber();
        if (this$phoneNumber == null ? other$phoneNumber != null : !this$phoneNumber.equals(other$phoneNumber)) return false;
        final java.lang.Object this$text = this.getText();
        final java.lang.Object other$text = other.getText();
        if (this$text == null ? other$text != null : !this$text.equals(other$text)) return false;
        final java.lang.Object this$networkCode = this.getNetworkCode();
        final java.lang.Object other$networkCode = other.getNetworkCode();
        if (this$networkCode == null ? other$networkCode != null : !this$networkCode.equals(other$networkCode)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof UssdResponseRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $sessionId = this.getSessionId();
        result = result * PRIME + ($sessionId == null ? 43 : $sessionId.hashCode());
        final java.lang.Object $serviceCode = this.getServiceCode();
        result = result * PRIME + ($serviceCode == null ? 43 : $serviceCode.hashCode());
        final java.lang.Object $phoneNumber = this.getPhoneNumber();
        result = result * PRIME + ($phoneNumber == null ? 43 : $phoneNumber.hashCode());
        final java.lang.Object $text = this.getText();
        result = result * PRIME + ($text == null ? 43 : $text.hashCode());
        final java.lang.Object $networkCode = this.getNetworkCode();
        result = result * PRIME + ($networkCode == null ? 43 : $networkCode.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "UssdResponseRequest(sessionId=" + this.getSessionId() + ", serviceCode=" + this.getServiceCode() + ", phoneNumber=" + this.getPhoneNumber() + ", text=" + this.getText() + ", networkCode=" + this.getNetworkCode() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UssdResponseRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UssdResponseRequest(final String sessionId, final String serviceCode, final String phoneNumber, final String text, final String networkCode) {
        this.sessionId = sessionId;
        this.serviceCode = serviceCode;
        this.phoneNumber = phoneNumber;
        this.text = text;
        this.networkCode = networkCode;
    }
}
