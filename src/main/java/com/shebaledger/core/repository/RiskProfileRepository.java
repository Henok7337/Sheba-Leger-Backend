package com.shebaledger.fraud_detection.repository;

import com.shebaledger.fraud_detection.entity.RiskProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * RiskProfileRepository
 * UPDATED: Optimized for String-based statuses and Tenant-wide risk assessment.
 * Aligned with the "Identity Hijacking Mitigation" in the Risk Framework.
 */
@Repository
public interface RiskProfileRepository extends JpaRepository<RiskProfile, UUID> {

    /**
     * Finds a member's risk profile by their User ID.
     */
    Optional<RiskProfile> findByUserId(UUID userId);

    /**
     * UPDATED: Returns the String status to match the decoupled entity.
     * Checks if a member is currently in a 'SUSPENDED' or 'HIGH_RISK' state.
     */
    @Query("SELECT rp.status FROM RiskProfile rp WHERE rp.userId = :userId")
    Optional<String> getStatusByUserId(@Param("userId") UUID userId);

    /**
     * UPDATED: Added @Modifying for the DML operation.
     * Updates the primary device binding for a user (Cryptographic Device Binding).
     */
    @Modifying
    @Query("UPDATE RiskProfile rp SET rp.primaryDeviceId = :deviceId WHERE rp.userId = :userId")
    void updateDeviceBinding(@Param("userId") UUID userId, @Param("deviceId") String deviceId);

    /**
     * NEW: Supports the NGO "Group Health Map".
     * Finds all members in a VSLA who meet specific risk criteria.
     */
    List<RiskProfile> findByTenantIdAndStatusIn(UUID tenantId, List<String> statuses);

    /**
     * NEW: Aggregates risk at the VSLA level.
     * Counts how many members are currently blocked by the fraud engine.
     */
    long countByTenantIdAndStatus(UUID tenantId, String status);
}
