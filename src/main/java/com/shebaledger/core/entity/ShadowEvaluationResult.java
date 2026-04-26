package com.shebaledger.core.entity;

import com.fasterxml.jackson.databind.JsonNode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;
import java.util.UUID;

/**
 * ShadowEvaluationResult
 * Entity for storing results from shadow mode fraud evaluations.
 * Used for A/B testing analytics and model performance comparison.
 */
@Entity
@Table(name = "shadow_evaluation_results")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShadowEvaluationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id")
    private VSLAGroup group;

    // Model version or experiment identifier
    @Column(name = "model_version", length = 100)
    private String modelVersion;

    // Overall risk score from the evaluation
    @Column(name = "risk_score")
    private Double riskScore;

    // Whether this evaluation would have triggered an alert
    @Column(name = "would_alert")
    private Boolean wouldAlert;

    // Severity level if alert would be triggered
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private FraudAlert.Severity severity;

    // Alert type if applicable
    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private FraudAlert.AlertType alertType;

    // Detailed evaluation results as JSON
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evaluation_details", columnDefinition = "jsonb")
    private JsonNode evaluationDetails;

    // Processing time in milliseconds
    @Column(name = "processing_time_ms")
    private Long processingTimeMs;

    @CreationTimestamp
    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt;

    // Whether this was a production evaluation or experimental
    @Column(name = "is_experimental")
    @Builder.Default
    private Boolean isExperimental = false;

}