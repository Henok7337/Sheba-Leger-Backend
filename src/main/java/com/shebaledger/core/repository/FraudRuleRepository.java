package com.shebaledger.core.repository;

import com.shebaledger.core.entity.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * FraudRuleRepository
 * INTEGRATED: Manages persistence for heuristic and AI rules within the Core.
 * Supports multi-tenancy by filtering rules based on the VSLA tenantId.
 */
@Repository
public interface FraudRuleRepository extends JpaRepository<FraudRule, UUID> {

    /**
     * Fetches all active rules for a specific tenant (NGO/VSLA group).
     * Essential for the FraudEngine to load the correct thresholds for a batch.
     */
    List<FraudRule> findByTenantIdAndIsActiveTrue(UUID tenantId);

    /**
     * Finds a rule by its specific name and tenant.
     * Useful for targeted updates or specific manual overrides via the Admin dashboard.
     */
    List<FraudRule> findByRuleNameAndTenantId(String ruleName, UUID tenantId);
}
