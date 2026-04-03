package com.shebaledger.core.dto.response;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

public class SmsTemplateResponse {
    private UUID id;
    private String templateName;
    private String type;
    private String body;
    private String description;
    private boolean active;
    private Instant createdAt;


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SmsTemplateResponseBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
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
        private boolean active;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SmsTemplateResponseBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder id(final UUID id) {
            this.id = id;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder templateName(final String templateName) {
            this.templateName = templateName;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder type(final String type) {
            this.type = type;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder body(final String body) {
            this.body = body;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder description(final String description) {
            this.description = description;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder active(final boolean active) {
            this.active = active;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse.SmsTemplateResponseBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplateResponse build() {
            return new SmsTemplateResponse(this.id, this.templateName, this.type, this.body, this.description, this.active, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SmsTemplateResponse.SmsTemplateResponseBuilder(id=" + this.id + ", templateName=" + this.templateName + ", type=" + this.type + ", body=" + this.body + ", description=" + this.description + ", active=" + this.active + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SmsTemplateResponse.SmsTemplateResponseBuilder builder() {
        return new SmsTemplateResponse.SmsTemplateResponseBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getId() {
        return this.id;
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
    public boolean isActive() {
        return this.active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setId(final UUID id) {
        this.id = id;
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

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActive(final boolean active) {
        this.active = active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public boolean equals(final java.lang.Object o) {
        if (o == this) return true;
        if (!(o instanceof SmsTemplateResponse)) return false;
        final SmsTemplateResponse other = (SmsTemplateResponse) o;
        if (!other.canEqual((java.lang.Object) this)) return false;
        if (this.isActive() != other.isActive()) return false;
        final java.lang.Object this$id = this.getId();
        final java.lang.Object other$id = other.getId();
        if (this$id == null ? other$id != null : !this$id.equals(other$id)) return false;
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
        final java.lang.Object this$createdAt = this.getCreatedAt();
        final java.lang.Object other$createdAt = other.getCreatedAt();
        if (this$createdAt == null ? other$createdAt != null : !this$createdAt.equals(other$createdAt)) return false;
        return true;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    protected boolean canEqual(final java.lang.Object other) {
        return other instanceof SmsTemplateResponse;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public int hashCode() {
        final int PRIME = 59;
        int result = 1;
        result = result * PRIME + (this.isActive() ? 79 : 97);
        final java.lang.Object $id = this.getId();
        result = result * PRIME + ($id == null ? 43 : $id.hashCode());
        final java.lang.Object $templateName = this.getTemplateName();
        result = result * PRIME + ($templateName == null ? 43 : $templateName.hashCode());
        final java.lang.Object $type = this.getType();
        result = result * PRIME + ($type == null ? 43 : $type.hashCode());
        final java.lang.Object $body = this.getBody();
        result = result * PRIME + ($body == null ? 43 : $body.hashCode());
        final java.lang.Object $description = this.getDescription();
        result = result * PRIME + ($description == null ? 43 : $description.hashCode());
        final java.lang.Object $createdAt = this.getCreatedAt();
        result = result * PRIME + ($createdAt == null ? 43 : $createdAt.hashCode());
        return result;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public java.lang.String toString() {
        return "SmsTemplateResponse(id=" + this.getId() + ", templateName=" + this.getTemplateName() + ", type=" + this.getType() + ", body=" + this.getBody() + ", description=" + this.getDescription() + ", active=" + this.isActive() + ", createdAt=" + this.getCreatedAt() + ")";
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SmsTemplateResponse() {
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SmsTemplateResponse(final UUID id, final String templateName, final String type, final String body, final String description, final boolean active, final Instant createdAt) {
        this.id = id;
        this.templateName = templateName;
        this.type = type;
        this.body = body;
        this.description = description;
        this.active = active;
        this.createdAt = createdAt;
    }
}
