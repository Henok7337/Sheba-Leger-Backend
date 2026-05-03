package com.shebaledger.core.entity;
import com.fasterxml.jackson.databind.JsonNode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "fraud_alerts")
public class FraudAlert {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID alertId;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private VSLAGroup group;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AlertType alertType;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(nullable = false)
    private Boolean isActive;
    private String resolvedBy;
    private Instant resolvedAt;
    @Column(length = 500)
    private String resolutionNote;
    @CreationTimestamp
    private Instant createdAt;

    // Tracks which specific heuristic or AI rule fired
    @Column(name = "rule_id")
    private UUID ruleId; 

    // Stores the 0.0 to 1.0 probability from the engine
    @Column(name = "risk_score")
    private Double riskScore; 

    // Stores the 'Reason' string (e.g., "Velocity limit reached")
    @Column(columnDefinition = "TEXT")
    private String justification; 

    // A permanent JSON snapshot of the transaction for audit
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_data", columnDefinition = "jsonb")
    private JsonNode evidenceData;

    // ACTIVE LEARNING: Feedback on alert accuracy
    @Column(name = "confirmed_fraud")
    private Boolean confirmedFraud; // null = unconfirmed, true = confirmed fraud, false = false positive

    @Column(name = "feedback_provided_by")
    private String feedbackProvidedBy;

    @Column(name = "feedback_provided_at")
    private Instant feedbackProvidedAt;

    @Column(name = "feedback_note", length = 1000)
    private String feedbackNote;

    // SHADOW MODE: Indicates if this alert was from shadow testing
    @Column(name = "is_shadow_mode")
    private Boolean isShadowMode = false;

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL;
    }


    public enum AlertType {
        VELOCITY_VIOLATION, ROUND_NUMBER_ANOMALY, UNUSUAL_WITHDRAWAL, DUPLICATE_TRANSACTION, ACCOUNT_TAKEOVER_RISK, INSIDER_FRAUD, AI_MODEL_DETECTION;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    private static Boolean $default$isActive() {
        return true;
    }


    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static class FraudAlertBuilder {
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID alertId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Member member;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private VSLAGroup group;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Transaction transaction;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Severity severity;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private AlertType alertType;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String description;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private boolean isActive$set;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Boolean isActive$value;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String resolvedBy;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant resolvedAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String resolutionNote;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant createdAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private UUID ruleId;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Double riskScore;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String justification;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private JsonNode evidenceData;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Boolean confirmedFraud;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String feedbackProvidedBy;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Instant feedbackProvidedAt;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private String feedbackNote;
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        private Boolean isShadowMode;

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        FraudAlertBuilder() {
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder alertId(final UUID alertId) {
            this.alertId = alertId;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder member(final Member member) {
            this.member = member;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder group(final VSLAGroup group) {
            this.group = group;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder transaction(final Transaction transaction) {
            this.transaction = transaction;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder severity(final Severity severity) {
            this.severity = severity;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder alertType(final AlertType alertType) {
            this.alertType = alertType;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder description(final String description) {
            this.description = description;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder isActive(final Boolean isActive) {
            this.isActive$value = isActive;
            isActive$set = true;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder resolvedBy(final String resolvedBy) {
            this.resolvedBy = resolvedBy;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder resolvedAt(final Instant resolvedAt) {
            this.resolvedAt = resolvedAt;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder resolutionNote(final String resolutionNote) {
            this.resolutionNote = resolutionNote;
            return this;
        }


        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder ruleId(final UUID ruleId) {
            this.ruleId = ruleId;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder riskScore(final Double riskScore) {
            this.riskScore = riskScore;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder justification(final String justification) {
            this.justification = justification;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder evidenceData(final JsonNode evidenceData) {
            this.evidenceData = evidenceData;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert.FraudAlertBuilder createdAt(final Instant createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        // ACTIVE LEARNING builder methods
        public FraudAlert.FraudAlertBuilder confirmedFraud(Boolean confirmedFraud) {
            this.confirmedFraud = confirmedFraud;
            return this;
        }

        public FraudAlert.FraudAlertBuilder feedbackProvidedBy(String feedbackProvidedBy) {
            this.feedbackProvidedBy = feedbackProvidedBy;
            return this;
        }

        public FraudAlert.FraudAlertBuilder feedbackProvidedAt(Instant feedbackProvidedAt) {
            this.feedbackProvidedAt = feedbackProvidedAt;
            return this;
        }

        public FraudAlert.FraudAlertBuilder feedbackNote(String feedbackNote) {
            this.feedbackNote = feedbackNote;
            return this;
        }

        public FraudAlert.FraudAlertBuilder isShadowMode(Boolean isShadowMode) {
            this.isShadowMode = isShadowMode;
            return this;
        }

        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public FraudAlert build() {
            Boolean isActive$value = this.isActive$value;
            if (!this.isActive$set) isActive$value = FraudAlert.$default$isActive();
            return new FraudAlert(this.alertId, this.member, this.group, this.transaction, this.severity, this.alertType, this.description, isActive$value, this.resolvedBy, this.resolvedAt, this.resolutionNote, this.createdAt, this.ruleId, this.riskScore, this.justification, this.evidenceData, this.confirmedFraud, this.feedbackProvidedBy, this.feedbackProvidedAt, this.feedbackNote, this.isShadowMode);
        }

        @java.lang.Override
        @java.lang.SuppressWarnings("all")
        @lombok.Generated
        public java.lang.String toString() {
            return "FraudAlert.FraudAlertBuilder(alertId=" + this.alertId + ", member=" + this.member + ", group=" + this.group + ", transaction=" + this.transaction + ", severity=" + this.severity + ", alertType=" + this.alertType + ", description=" + this.description + ", isActive$value=" + this.isActive$value + ", resolvedBy=" + this.resolvedBy + ", resolvedAt=" + this.resolvedAt + ", resolutionNote=" + this.resolutionNote + ", createdAt=" + this.createdAt + ")";
        }
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public static FraudAlert.FraudAlertBuilder builder() {
        return new FraudAlert.FraudAlertBuilder();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public UUID getAlertId() {
        return this.alertId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Member getMember() {
        return this.member;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public VSLAGroup getGroup() {
        return this.group;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Transaction getTransaction() {
        return this.transaction;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Severity getSeverity() {
        return this.severity;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public AlertType getAlertType() {
        return this.alertType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getDescription() {
        return this.description;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Boolean getIsActive() {
        return this.isActive;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getResolvedBy() {
        return this.resolvedBy;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getResolvedAt() {
        return this.resolvedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public String getResolutionNote() {
        return this.resolutionNote;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public Instant getCreatedAt() {
        return this.createdAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAlertId(final UUID alertId) {
        this.alertId = alertId;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setMember(final Member member) {
        this.member = member;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setGroup(final VSLAGroup group) {
        this.group = group;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setTransaction(final Transaction transaction) {
        this.transaction = transaction;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setSeverity(final Severity severity) {
        this.severity = severity;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setAlertType(final AlertType alertType) {
        this.alertType = alertType;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setDescription(final String description) {
        this.description = description;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setIsActive(final Boolean isActive) {
        this.isActive = isActive;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolvedBy(final String resolvedBy) {
        this.resolvedBy = resolvedBy;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolvedAt(final Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setResolutionNote(final String resolutionNote) {
        this.resolutionNote = resolutionNote;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public void setCreatedAt(final Instant createdAt) {
        this.createdAt = createdAt;
    }

    // ACTIVE LEARNING getters and setters
    public Boolean getConfirmedFraud() {
        return this.confirmedFraud;
    }

    public void setConfirmedFraud(Boolean confirmedFraud) {
        this.confirmedFraud = confirmedFraud;
    }

    public String getFeedbackProvidedBy() {
        return this.feedbackProvidedBy;
    }

    public void setFeedbackProvidedBy(String feedbackProvidedBy) {
        this.feedbackProvidedBy = feedbackProvidedBy;
    }

    public Instant getFeedbackProvidedAt() {
        return this.feedbackProvidedAt;
    }

    public void setFeedbackProvidedAt(Instant feedbackProvidedAt) {
        this.feedbackProvidedAt = feedbackProvidedAt;
    }

    public String getFeedbackNote() {
        return this.feedbackNote;
    }

    public void setFeedbackNote(String feedbackNote) {
        this.feedbackNote = feedbackNote;
    }

    public JsonNode getEvidenceData() {
        return this.evidenceData;
    }

    public Boolean getIsShadowMode() {
        return this.isShadowMode;
    }

    public void setIsShadowMode(Boolean isShadowMode) {
        this.isShadowMode = isShadowMode;
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudAlert() {
        this.isActive = FraudAlert.$default$isActive();
    }

    @java.lang.SuppressWarnings("all")
    @lombok.Generated
    public FraudAlert(final UUID alertId, final Member member, final VSLAGroup group, final Transaction transaction, final Severity severity, final AlertType alertType, final String description, final Boolean isActive, final String resolvedBy, final Instant resolvedAt, final String resolutionNote, final Instant createdAt, final UUID ruleId, final Double riskScore, final String justification, final JsonNode evidenceData, final Boolean confirmedFraud, final String feedbackProvidedBy, final Instant feedbackProvidedAt, final String feedbackNote, final Boolean isShadowMode) {
        this.alertId = alertId;
        this.member = member;
        this.group = group;
        this.transaction = transaction;
        this.severity = severity;
        this.alertType = alertType;
        this.description = description;
        this.isActive = isActive;
        this.resolvedBy = resolvedBy;
        this.resolvedAt = resolvedAt;
        this.resolutionNote = resolutionNote;
        this.createdAt = createdAt;
        this.ruleId = ruleId;
        this.riskScore = riskScore;
        this.justification = justification;
        this.evidenceData = evidenceData;
        this.confirmedFraud = confirmedFraud;
        this.feedbackProvidedBy = feedbackProvidedBy;
        this.feedbackProvidedAt = feedbackProvidedAt;
        this.feedbackNote = feedbackNote;
        this.isShadowMode = isShadowMode;
    }
}
