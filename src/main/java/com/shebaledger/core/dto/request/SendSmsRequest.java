package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.*;
import java.util.*;

public class SendSmsRequest {
    @NotEmpty
    private List<String> phoneNumbers;
    private String message;
    private UUID templateId;
    private Map<String, String> templateVariables;
    @Setter
    @Getter
    private java.util.UUID locationId;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SendSmsRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private List<String> phoneNumbers;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String message;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID templateId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Map<String, String> templateVariables;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SendSmsRequestBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SendSmsRequest.SendSmsRequestBuilder phoneNumbers(final List<String> phoneNumbers) {
            this.phoneNumbers = phoneNumbers;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SendSmsRequest.SendSmsRequestBuilder message(final String message) {
            this.message = message;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SendSmsRequest.SendSmsRequestBuilder templateId(final UUID templateId) {
            this.templateId = templateId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SendSmsRequest.SendSmsRequestBuilder templateVariables(final Map<String, String> templateVariables) {
            this.templateVariables = templateVariables;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SendSmsRequest build() {
            return new SendSmsRequest(this.phoneNumbers, this.message, this.templateId, this.templateVariables);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SendSmsRequest.SendSmsRequestBuilder(phoneNumbers=" + this.phoneNumbers + ", message=" + this.message + ", templateId=" + this.templateId + ", templateVariables=" + this.templateVariables + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SendSmsRequest.SendSmsRequestBuilder builder() {
        return new SendSmsRequest.SendSmsRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public List<String> getPhoneNumbers() {
        return this.phoneNumbers;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getMessage() {
        return this.message;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getTemplateId() {
        return this.templateId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Map<String, String> getTemplateVariables() {
        return this.templateVariables;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setPhoneNumbers(final List<String> phoneNumbers) {
        this.phoneNumbers = phoneNumbers;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMessage(final String message) {
        this.message = message;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTemplateId(final UUID templateId) {
        this.templateId = templateId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTemplateVariables(final Map<String, String> templateVariables) {
        this.templateVariables = templateVariables;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof SendSmsRequest)) return false;
        final SendSmsRequest other = (SendSmsRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$phoneNumbers = this.getPhoneNumbers();
        final java.lang.Object other$phoneNumbers = other.getPhoneNumbers();
        if (this$phoneNumbers == null ? other$phoneNumbers != null : !this$phoneNumbers.equals(other$phoneNumbers)) return false;
        final java.lang.Object this$message = this.getMessage();
        final java.lang.Object other$message = other.getMessage();
        if (this$message == null ? other$message != null : !this$message.equals(other$message)) return false;
        final java.lang.Object this$templateId = this.getTemplateId();
        final java.lang.Object other$templateId = other.getTemplateId();
        if (this$templateId == null ? other$templateId != null : !this$templateId.equals(other$templateId)) return false;
        final java.lang.Object this$templateVariables = this.getTemplateVariables();
        final java.lang.Object other$templateVariables = other.getTemplateVariables();
        if (this$templateVariables == null ? other$templateVariables != null : !this$templateVariables.equals(other$templateVariables)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof SendSmsRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $phoneNumbers = this.getPhoneNumbers();
        result = result * PRIME + ($phoneNumbers == null ? 43 : $phoneNumbers.hashCode());
        final java.lang.Object $message = this.getMessage();
        result = result * PRIME + ($message == null ? 43 : $message.hashCode());
        final java.lang.Object $templateId = this.getTemplateId();
        result = result * PRIME + ($templateId == null ? 43 : $templateId.hashCode());
        final java.lang.Object $templateVariables = this.getTemplateVariables();
        result = result * PRIME + ($templateVariables == null ? 43 : $templateVariables.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "SendSmsRequest(phoneNumbers=" + this.getPhoneNumbers() + ", message=" + this.getMessage() + ", templateId=" + this.getTemplateId() + ", templateVariables=" + this.getTemplateVariables() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SendSmsRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SendSmsRequest(final List<String> phoneNumbers, final String message, final UUID templateId, final Map<String, String> templateVariables) {
        this.phoneNumbers = phoneNumbers;
        this.message = message;
        this.templateId = templateId;
        this.templateVariables = templateVariables;
    }
}
