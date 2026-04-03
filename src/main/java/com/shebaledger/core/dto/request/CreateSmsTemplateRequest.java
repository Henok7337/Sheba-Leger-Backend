package com.shebaledger.core.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

public class CreateSmsTemplateRequest {
    @NotBlank
    @Size(max = 100)
    private String templateName;
    @NotBlank
    private String type;
    @NotBlank
    @Size(max = 1000)
    private String body;
    @Size(max = 200)
    private String description;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class CreateSmsTemplateRequestBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String templateName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String type;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String body;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String description;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        CreateSmsTemplateRequestBuilder() {
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder templateName(final String templateName) {
            this.templateName = templateName;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder type(final String type) {
            this.type = type;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder body(final String body) {
            this.body = body;
            return this;
        }

        /**
         * @return {@code this}.
         */
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder description(final String description) {
            this.description = description;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public CreateSmsTemplateRequest build() {
            return new CreateSmsTemplateRequest(this.templateName, this.type, this.body, this.description);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder(templateName=" + this.templateName + ", type=" + this.type + ", body=" + this.body + ", description=" + this.description + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder builder() {
        return new CreateSmsTemplateRequest.CreateSmsTemplateRequestBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getTemplateName() {
        return this.templateName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getType() {
        return this.type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getBody() {
        return this.body;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDescription() {
        return this.description;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTemplateName(final String templateName) {
        this.templateName = templateName;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setType(final String type) {
        this.type = type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setBody(final String body) {
        this.body = body;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDescription(final String description) {
        this.description = description;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof CreateSmsTemplateRequest)) return false;
        final CreateSmsTemplateRequest other = (CreateSmsTemplateRequest) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        final java.lang.Object this$templateName = this.getTemplateName();
        final java.lang.Object other$templateName = other.getTemplateName();
        if (this$templateName == null ? other$templateName != null : !this$templateName.equals(other$templateName)) return false;
        final java.lang.Object this$type = this.getType();
        final java.lang.Object other$type = other.getType();
        if (this$type == null ? other$type != null : !this$type.equals(other$type)) return false;
        final java.lang.Object this$body = this.getBody();
        final java.lang.Object other$body = other.getBody();
        if (this$body == null ? other$body != null : !this$body.equals(other$body)) return false;
        final java.lang.Object this$description = this.getDescription();
        final java.lang.Object other$description = other.getDescription();
        if (this$description == null ? other$description != null : !this$description.equals(other$description)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof CreateSmsTemplateRequest;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        final java.lang.Object $templateName = this.getTemplateName();
        result = result * PRIME + ($templateName == null ? 43 : $templateName.hashCode());
        final java.lang.Object $type = this.getType();
        result = result * PRIME + ($type == null ? 43 : $type.hashCode());
        final java.lang.Object $body = this.getBody();
        result = result * PRIME + ($body == null ? 43 : $body.hashCode());
        final java.lang.Object $description = this.getDescription();
        result = result * PRIME + ($description == null ? 43 : $description.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "CreateSmsTemplateRequest(templateName=" + this.getTemplateName() + ", type=" + this.getType() + ", body=" + this.getBody() + ", description=" + this.getDescription() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CreateSmsTemplateRequest() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public CreateSmsTemplateRequest(final String templateName, final String type, final String body, final String description) {
        this.templateName = templateName;
        this.type = type;
        this.body = body;
        this.description = description;
    }
}
