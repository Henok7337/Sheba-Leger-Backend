package com.shebaledger.core.repository;

import com.shebaledger.core.entity.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * FraudRuleRepository
 * Supports multi-tenancy: each VSLA group can have custom rules.
 * Rules seeded with GLOBAL_TENANT_ID apply to all groups as defaults.
 */
@Repository
public interface FraudRuleRepository extends JpaRepository<FraudRule, UUID> {

    /**
     * The global-tenant sentinel UUID used in V15 migration for system-wide default rules.
     * Any group that has no tenant-specific rule will fall through to these.
     */
    UUID GLOBAL_TENANT_ID = new UUID(0L, 0L); // 00000000-0000-0000-0000-000000000000

    /**
     * Returns active rules for the given tenant PLUS any global default rules
     * (tenant_id = 00000000-0000-0000-0000-000000000000).
     * Tenant-specific rules are returned first so they take precedence over globals.
     */
    @Query("SELECT r FROM FraudRule r WHERE r.isActive = true " +
           "AND (r.tenantId = :tenantId OR r.tenantId = :globalId) " +
           "ORDER BY r.tenantId DESC")
    List<FraudRule> findActiveRulesForTenant(
            @Param("tenantId") UUID tenantId,
            @Param("globalId") UUID globalId);

    /**
     * Finds a named rule for the given tenant, falling back to the global rule
     * if no tenant-specific override exists.
     */
    @Query("SELECT r FROM FraudRule r WHERE r.ruleName = :ruleName AND r.isActive = true " +
           "AND (r.tenantId = :tenantId OR r.tenantId = :globalId) " +
           "ORDER BY r.tenantId DESC")
    List<FraudRule> findByRuleNameForTenant(
            @Param("ruleName") String ruleName,
            @Param("tenantId") UUID tenantId,
            @Param("globalId") UUID globalId);

    // Legacy exact-match queries retained for direct admin operations
    List<FraudRule> findByTenantIdAndIsActiveTrue(UUID tenantId);
    List<FraudRule> findByRuleNameAndTenantId(String ruleName, UUID tenantId);
}
