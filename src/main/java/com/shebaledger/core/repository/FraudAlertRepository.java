package com.shebaledger.core.repository;

import com.shebaledger.core.dto.response.CliqueProjection;
import com.shebaledger.core.entity.FraudAlert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {
    
    @EntityGraph(attributePaths = {"member", "group"})
    List<FraudAlert> findByIsActiveTrue();

    List<FraudAlert> findByMember_Id(UUID memberId);

    @EntityGraph(attributePaths = {"member", "group"})
    List<FraudAlert> findBySeverity(FraudAlert.Severity severity);

    List<FraudAlert> findByConfirmedFraudIsNullAndIsActiveTrue();
    Page<FraudAlert> findByConfirmedFraudIsNullAndIsActiveTrue(Pageable pageable);

    boolean existsByTransaction_IdAndRuleId(UUID transactionId, UUID ruleId);

    @Query("SELECT f FROM FraudAlert f WHERE f.group.id = :gid ORDER BY f.createdAt DESC")
    Page<FraudAlert> findByGroupId(@Param("gid") UUID groupId, Pageable pageable);

    @EntityGraph(attributePaths = {"member", "group"})
    @Query("SELECT f FROM FraudAlert f ORDER BY f.createdAt DESC")
    List<FraudAlert> findAllWithMemberAndGroup();

    @EntityGraph(attributePaths = {"member", "group"})
    @Query("SELECT f FROM FraudAlert f WHERE f.alertId = :alertId")
    java.util.Optional<FraudAlert> findDetailedByAlertId(@Param("alertId") UUID alertId);

    long countByConfirmedFraudIsNullAndIsActiveTrue();
    long countByConfirmedFraudIsTrueAndIsActiveTrue();
    long countByConfirmedFraudIsNotNullAndIsActiveTrue();

    // Feedback stats — count across all alerts regardless of isActive
    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.confirmedFraud IS NOT NULL")
    long countAllWithFeedback();

    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.confirmedFraud = true")
    long countAllConfirmedFraud();

    @EntityGraph(attributePaths = {"member", "group"})
    @Query(value = "SELECT f FROM FraudAlert f WHERE f.group.id = :gid",
           countQuery = "SELECT COUNT(f) FROM FraudAlert f WHERE f.group.id = :gid")
    Page<FraudAlert> findGroupAlertsWithDetails(@Param("gid") UUID groupId, Pageable pageable);

    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.createdAt > :since AND f.isActive = true")
    long countActiveAlertsSince(@Param("since") Instant since);

    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.severity = :severity AND f.isActive = true")
    long countBySeverityAndIsActiveTrue(@Param("severity") FraudAlert.Severity severity);

    // --- GRAPH ANALYSIS QUERIES ---

    @Query(value = """
        SELECT f.member_id AS userId, COUNT(*) AS hitCount 
        FROM fraud_alerts f 
        WHERE f.group_id = :groupId 
          AND f.alert_type = 'INSIDER_FRAUD' 
          AND f.created_at > now() - interval '24 hours'
        GROUP BY f.member_id 
        HAVING COUNT(*) > 3""", nativeQuery = true)
    List<CliqueProjection> findLeadershipOverrideCollusions(@Param("groupId") UUID groupId);

    // Finds members with 2+ INSIDER_FRAUD alerts in the last 24 hours whose alerts
    // do not match the leadership-collusion description pattern — these represent
    // data-integrity violations (checksum tampering, attendance spoofing, etc.)
    // rather than aggregate collusion patterns caught by the leadership query above.
    @Query(value = """
        SELECT f.member_id AS userId, COUNT(*) AS hitCount
        FROM fraud_alerts f
        WHERE f.group_id = :groupId
          AND f.alert_type = 'INSIDER_FRAUD'
          AND f.description NOT LIKE 'Internal Collusion Vector%'
          AND f.created_at > now() - interval '24 hours'
        GROUP BY f.member_id
        HAVING COUNT(*) >= 2""", nativeQuery = true)
    List<CliqueProjection> findRetroactiveTamperingAnomalies(@Param("groupId") UUID groupId);

    // --- SUMMARY VIEWS ---

    @Query(value = """
        SELECT fa.alert_id AS alertId, fa.member_id AS memberId, fa.group_id AS groupId, 
               CAST(fa.severity AS VARCHAR) AS severity, CAST(fa.alert_type AS VARCHAR) AS alertType, 
               fa.description AS description, m.full_name AS memberName, fa.resolved_by AS resolvedBy, 
               fa.resolution_note AS resolutionNote, fa.is_active AS isActive, fa.resolved_at AS resolvedAt, 
               fa.created_at AS createdAt
        FROM fraud_alerts fa LEFT JOIN members m ON m.id = fa.member_id
        WHERE fa.is_active = true ORDER BY fa.created_at DESC""", nativeQuery = true)
    Page<FraudAlertSummaryView> findRecentActiveAlertSummaries(Pageable pageable);

    @Query(value = """
        SELECT fa.alert_id AS alertId, fa.member_id AS memberId, fa.group_id AS groupId, 
               CAST(fa.severity AS VARCHAR) AS severity, CAST(fa.alert_type AS VARCHAR) AS alertType, 
               fa.description AS description, m.full_name AS memberName, fa.resolved_by AS resolvedBy, 
               fa.resolution_note AS resolutionNote, fa.is_active AS isActive, fa.resolved_at AS resolvedAt, 
               fa.created_at AS createdAt
        FROM fraud_alerts fa LEFT JOIN members m ON m.id = fa.member_id
        WHERE (:groupId IS NULL OR fa.group_id = :groupId)
          AND (:severity IS NULL OR UPPER(CAST(fa.severity AS VARCHAR)) = UPPER(:severity))
          AND (:active IS NULL OR fa.is_active = :active)
        ORDER BY fa.created_at DESC""", nativeQuery = true)
    List<FraudAlertSummaryView> findAlertSummaries(@Param("groupId") UUID groupId, @Param("severity") String severity, @Param("active") Boolean active);

    @Query(value = """
        SELECT fa.alert_id AS alertId, fa.member_id AS memberId, fa.group_id AS groupId, 
               CAST(fa.severity AS VARCHAR) AS severity, CAST(fa.alert_type AS VARCHAR) AS alertType, 
               fa.description AS description, m.full_name AS memberName, fa.resolved_by AS resolvedBy, 
               fa.resolution_note AS resolutionNote, fa.is_active AS isActive, fa.resolved_at AS resolvedAt, 
               fa.created_at AS createdAt
        FROM fraud_alerts fa LEFT JOIN members m ON m.id = fa.member_id
        WHERE fa.confirmed_fraud IS NULL AND fa.is_active = true ORDER BY fa.created_at DESC""", nativeQuery = true)
    Page<FraudAlertSummaryView> findPendingReviewAlertSummaries(Pageable pageable);

    /** Used to enforce SMS alert cooldown — counts recent alerts for a member within a time window. */
    long countByMember_IdAndCreatedAtAfter(UUID memberId, java.time.Instant since);

    interface FraudAlertSummaryView {
        Object getAlertId();
        Object getMemberId();
        Object getGroupId();
        String getSeverity();
        String getAlertType();
        String getDescription();
        String getMemberName();
        String getResolvedBy();
        String getResolutionNote();
        Boolean getIsActive();
        Object getResolvedAt();
        Object getCreatedAt();
    }
}
