package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sms_templates")
public class SmsTemplate {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(nullable = false, unique = true, length = 100)
    private String templateName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private TemplateType type;

    @Column(nullable = false, length = 1000)
    private String body;
    @Column(nullable = false)
    private Boolean active;
    @Column(length = 200)
    private String description;
    @CreationTimestamp
    private Instant createdAt;


    public enum TemplateType {
        MEETING_REMINDER, CONTRIBUTION_CONFIRM, LOAN_APPROVED, LOAN_REJECTED, REPAYMENT_REMINDER, SHARE_OUT_NOTIFY, FRAUD_ALERT, CUSTOM;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Boolean $default$active() {
        return true;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class SmsTemplateBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID id;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String templateName;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private TemplateType type;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String body;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean active$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Boolean active$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String description;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        SmsTemplateBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder id(final UUID id) {
            this.id = id;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder templateName(final String templateName) {
            this.templateName = templateName;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder type(final TemplateType type) {
            this.type = type;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder body(final String body) {
            this.body = body;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder active(final Boolean active) {
            this.active$value = active;
            active$set = true;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder description(final String description) {
            this.description = description;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate.SmsTemplateBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public SmsTemplate build() {
            Boolean active$value = this.active$value;
            if (!this.active$set) active$value = SmsTemplate.$default$active();
            return new SmsTemplate(this.id, this.templateName, this.type, this.body, active$value, this.description, this.createdAt);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "SmsTemplate.SmsTemplateBuilder(id=" + this.id + ", templateName=" + this.templateName + ", type=" + this.type + ", body=" + this.body + ", active$value=" + this.active$value + ", description=" + this.description + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static SmsTemplate.SmsTemplateBuilder builder() {
        return new SmsTemplate.SmsTemplateBuilder();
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
    public TemplateType getType() {
        return this.type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getBody() {
        return this.body;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Boolean getActive() {
        return this.active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDescription() {
        return this.description;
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
    public void setType(final TemplateType type) {
        this.type = type;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setBody(final String body) {
        this.body = body;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setActive(final Boolean active) {
        this.active = active;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDescription(final String description) {
        this.description = description;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SmsTemplate() {
        this.active = SmsTemplate.$default$active();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public SmsTemplate(final UUID id, final String templateName, final TemplateType type, final String body, final Boolean active, final String description, final Instant createdAt) {
        this.id = id;
        this.templateName = templateName;
        this.type = type;
        this.body = body;
        this.active = active;
        this.description = description;
        this.createdAt = createdAt;
    }
}
