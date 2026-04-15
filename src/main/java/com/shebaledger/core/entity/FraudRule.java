package com.shebaledger.fraud_detection.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * FraudRule Entity
 * UPDATED: Completely self-contained (no BaseEntity extension).
 * Defines specific heuristic criteria (BEHAVIORAL, LIMIT, VELOCITY, BENFORD).
 * Aligned with the standalone V5__Risk_Management.sql schema.
 */
@Entity
@Table(name = "fraud_rules")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FraudRule {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "rule_name", nullable = false, length = 100)
    private String ruleName; // e.g., "BENFORD_LAW_CHECK", "VELOCITY_LIMIT"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private RuleCategory category;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "threshold_value", nullable = false, precision = 19, scale = 2)
    private BigDecimal thresholdValue;

    @Column(name = "risk_level", nullable = false, length = 20)
    private String riskLevel; // LOW, MEDIUM, CRITICAL

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;

    /**
     * Optional JSON field for complex rule logic parameters 
     * (e.g., specific time windows for velocity calculations).
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "logic_parameters", columnDefinition = "jsonb")
    private String logicParameters;

    // Auditing fields incorporated directly (BaseEntity Flattening)
    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum RuleCategory {
        BEHAVIORAL,
        LIMIT,
        VELOCITY,
        CLIQUE,
        BENFORD,
        INTEGRITY
    }
}
