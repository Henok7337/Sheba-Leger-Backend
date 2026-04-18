package com.shebaledger.core.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * FraudAlert
 * EXTENDED: We are adding AI-driven fields to the existing Core Entity.
 * No existing Core functionality (Member/Group/Transaction links) has been removed.
 */
@Entity
@Table(name = "fraud_alerts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudAlert {

    // --- EXISTING CORE FIELDS (PRESERVED) ---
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

    // --- NEW FRAUD SYSTEM FIELDS (ADDED) ---
    
    @Column(name = "rule_id")
    private UUID ruleId; // Links to the specific FraudRule triggered

    @Column(name = "risk_score")
    private Double riskScore; // The 0.0 - 1.0 score from XGBoost/Heuristics

    @Column(columnDefinition = "TEXT")
    private String justification; // The "Reason" for the AI's decision

    /**
     * Snapshot of the transaction data at the time of alert.
     * Essential for auditing if the original transaction is later modified.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_data", columnDefinition = "jsonb")
    private JsonNode evidenceData;

    // --- EXISTING ENUMS (PRESERVED) ---

    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL;
    }

    public enum AlertType {
        VELOCITY_VIOLATION, 
        ROUND_NUMBER_ANOMALY, 
        UNUSUAL_WITHDRAWAL, 
        DUPLICATE_TRANSACTION, 
        ACCOUNT_TAKEOVER_RISK, 
        INSIDER_FRAUD,
        AI_MODEL_DETECTION // Added for XGBoost results
    }
}
