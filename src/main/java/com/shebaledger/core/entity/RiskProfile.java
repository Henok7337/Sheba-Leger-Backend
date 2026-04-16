package com.shebaledger.fraud_detection.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RiskProfile Entity
 * UPDATED: Completely self-contained (no BaseEntity extension).
 * Tracks the ongoing security health and status of individual members.
 * Aligned with standalone V5__Risk_Management.sql schema.
 */
@Entity
@Table(name = "risk_profiles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    // Link to User (Identity Service) - No JPA Foreign Key
    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    // Link to VSLA Group (Tenant Service) - No JPA Foreign Key
    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    /**
     * Aggregated risk score (0.0 to 1.0).
     */
    @Column(name = "current_risk_score", nullable = false)
    @Builder.Default
    private Double currentRiskScore = 0.0;

    /**
     * Current status: LOW_RISK, MEDIUM_RISK, HIGH_RISK, SUSPENDED.
     */
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private String status = "LOW_RISK";

    /**
     * Tracks the last successful biometric verification via Fayda ID.
     */
    @Column(name = "last_identity_verification")
    private LocalDateTime lastIdentityVerification;

    /**
     * Hardware ID for Cryptographic Device Binding checks.
     */
    @Column(name = "primary_device_id")
    private String primaryDeviceId;

    @Column(name = "last_risk_assessment")
    private LocalDateTime lastRiskAssessment;

    // Audit fields incorporated directly (BaseEntity Flattening)
    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;
}
