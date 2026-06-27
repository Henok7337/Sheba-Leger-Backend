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
@Getter
@Setter
@Builder
@AllArgsConstructor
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

    @Builder.Default
    @Column(nullable = false)
    private Boolean isActive = true;

    private String resolvedBy;
    private Instant resolvedAt;

    @Column(length = 500)
    private String resolutionNote;

    @CreationTimestamp
    private Instant createdAt;

    /** Tracks which specific heuristic or AI rule fired. */
    @Column(name = "rule_id")
    private UUID ruleId;

    /** Stores the 0.0 to 1.0 probability from the engine. */
    @Column(name = "risk_score")
    private Double riskScore;

    /** Stores the 'Reason' string (e.g. "Velocity limit reached"). */
    @Column(columnDefinition = "TEXT")
    private String justification;

    /** A permanent JSON snapshot of the transaction for audit. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_data", columnDefinition = "jsonb")
    private JsonNode evidenceData;

    // ACTIVE LEARNING: feedback on alert accuracy.
    /** null = unconfirmed, true = confirmed fraud, false = false positive. */
    @Column(name = "confirmed_fraud")
    private Boolean confirmedFraud;

    @Column(name = "feedback_provided_by")
    private String feedbackProvidedBy;

    @Column(name = "feedback_provided_at")
    private Instant feedbackProvidedAt;

    @Column(name = "feedback_note", length = 1000)
    private String feedbackNote;

    /** SHADOW MODE: indicates if this alert was produced during shadow testing. */
    @Column(name = "is_shadow_mode")
    private Boolean isShadowMode;

    /**
     * JPA and direct {@code new FraudAlert()} construction apply the same isActive default the
     * builder applies via {@code @Builder.Default}, and keep isShadowMode=false (the builder path
     * leaves it null unless set, matching the prior behavior).
     */
    public FraudAlert() {
        this.isActive = true;
        this.isShadowMode = false;
    }

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL;
    }

    public enum AlertType {
        VELOCITY_VIOLATION, ROUND_NUMBER_ANOMALY, UNUSUAL_WITHDRAWAL, DUPLICATE_TRANSACTION, ACCOUNT_TAKEOVER_RISK, INSIDER_FRAUD, AI_MODEL_DETECTION;
    }
}
