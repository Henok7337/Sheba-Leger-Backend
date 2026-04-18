package com.shebaledger.core.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RiskProfile
 * INTEGRATED: Tracks the security health, biometric status, and device binding of members.
 * Linked directly to the Core Member entity for instant verification.
 */
@Entity
@Table(name = "member_risk_profiles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RiskProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    // RUTHLESS: Direct JPA link to the Core Member
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false, unique = true)
    private Member member;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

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
     * Preservation of Fayda ID / Biometric verification timestamp.
     */
    @Column(name = "last_identity_verification")
    private LocalDateTime lastIdentityVerification;

    /**
     * Cryptographic Device Binding: Ensures account isn't used on unauthorized hardware.
     */
    @Column(name = "primary_device_id")
    private String primaryDeviceId;

    @Column(name = "last_risk_assessment")
    private LocalDateTime lastRiskAssessment;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;
}
