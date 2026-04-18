package com.shebaledger.core.repository;

import com.shebaledger.core.entity.RiskProfile;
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
 * INTEGRATED: Optimized for String-based statuses and Tenant-wide risk assessment.
 * Directly supports "Identity Hijacking Mitigation" within the Core database.
 */
@Repository
public interface RiskProfileRepository extends JpaRepository<RiskProfile, UUID> {

    /**
     * Finds a member's risk profile by their Core Member ID.
     */
    Optional<RiskProfile> findByMemberId(UUID memberId);

    /**
     * RUTHLESS OPTIMIZATION: Fetches ONLY the status string.
     * Prevents loading the full object into memory when we just need a quick block check.
     */
    @Query("SELECT rp.status FROM RiskProfile rp WHERE rp.member.id = :memberId")
    Optional<String> getStatusByMemberId(@Param("memberId") UUID memberId);

    /**
     * UPDATED: Cryptographic Device Binding update.
     * Uses @Modifying to handle the update directly in the database.
     */
    @Modifying
    @Query("UPDATE RiskProfile rp SET rp.primaryDeviceId = :deviceId WHERE rp.member.id = :memberId")
    void updateDeviceBinding(@Param("memberId") UUID memberId, @Param("deviceId") String deviceId);

    /**
     * NGO Group Health Map: Finds all members in a VSLA with specific risk profiles.
     */
    List<RiskProfile> findByTenantIdAndStatusIn(UUID tenantId, List<String> statuses);

    /**
     * Aggregates risk at the VSLA level.
     * Used for the NGO Dashboard to count blocked members.
     */
    long countByTenantIdAndStatus(UUID tenantId, String status);
}
