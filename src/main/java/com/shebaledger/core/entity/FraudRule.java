package com.shebaledger.core.entity;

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
 * FraudRule
 * INTEGRATED: Defines the thresholds and AI parameters for fraud detection.
 * Preserves JSONB logic parameters and optimistic locking from the standalone build.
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
    private String ruleName;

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
     * Logic Parameters: Holds JSON configurations (e.g., custom time windows).
     * RUTHLESS: Uses Core Server's JSONB support for high-performance parsing.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "logic_parameters", columnDefinition = "jsonb")
    private String logicParameters;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false, nullable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    public enum RuleCategory {
        BEHAVIORAL, // XGBoost AI model — per-transaction pattern detection
        LIMIT,      // Hard cap amounts
        BENFORD,    // Statistical digit-distribution analysis (batch/nightly)
        INTEGRITY,  // Attendance gate — cross-references contributions vs. presence
        COLLUSION   // Device-sharing / multi-member account fraud
    }
}
