package com.shebaledger.core.repository;

import com.shebaledger.core.entity.FraudAlert;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {
    List<FraudAlert> findByIsActiveTrue();
    List<FraudAlert> findByMember_Id(UUID memberId);
    List<FraudAlert> findBySeverity(FraudAlert.Severity severity);

    // ACTIVE LEARNING: Find alerts awaiting feedback
    List<FraudAlert> findByConfirmedFraudIsNullAndIsActiveTrue();
    Page<FraudAlert> findByConfirmedFraudIsNullAndIsActiveTrue(Pageable pageable);

    // PREVENT DOUBLE PERSISTENCE: Check for existing alerts
    boolean existsByTransaction_IdAndRuleId(UUID transactionId, UUID ruleId);

    @Query("SELECT f FROM FraudAlert f WHERE f.group.id = :gid ORDER BY f.createdAt DESC")
    Page<FraudAlert> findByGroupId(@Param("gid") UUID groupId, Pageable pageable);

    @Query("SELECT COUNT(f) FROM FraudAlert f WHERE f.createdAt > :since AND f.isActive = true")
    long countActiveAlertsSince(@Param("since") Instant since);

    @Query("SELECT f FROM FraudAlert f WHERE f.member.id = :mid AND f.createdAt > :since")
    List<FraudAlert> findRecentByMember(@Param("mid") UUID memberId,
                                        @Param("since") Instant since);

    @Query(value = "SELECT f.member_id AS userId, f.evidence_data->>'deviceId' AS deviceId, COUNT(DISTINCT f.member_id) AS hitCount " +
                   "FROM fraud_alerts f " +
                   "WHERE f.group_id = :groupId AND f.evidence_data->>'deviceId' IS NOT NULL " +
                   "GROUP BY f.evidence_data->>'deviceId' " +
                   "HAVING COUNT(DISTINCT f.member_id) > 1", nativeQuery = true)
    List<com.shebaledger.core.dto.response.CliqueProjection> findDeviceSharingCliques(@Param("groupId") UUID groupId);

    @Query(value = "SELECT f.member_id AS userId, NULL AS deviceId, COUNT(*) AS hitCount " +
                   "FROM fraud_alerts f " +
                   "WHERE f.group_id = :groupId AND f.created_at > now() - interval '1 minute' " +
                   "GROUP BY f.member_id " +
                   "HAVING COUNT(*) > 5", nativeQuery = true)
    List<com.shebaledger.core.dto.response.CliqueProjection> findVelocityAnomalies(@Param("groupId") UUID groupId);
}
