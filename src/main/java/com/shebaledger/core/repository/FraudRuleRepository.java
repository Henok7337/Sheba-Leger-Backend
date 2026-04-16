package com.shebaledger.fraud_detection.repository;

import com.shebaledger.fraud_detection.entity.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * FraudRuleRepository
 * Handles persistence for heuristic rules.
 * Supports multi-tenancy by filtering rules based on the VSLA tenantId.
 */
@Repository
public interface FraudRuleRepository extends JpaRepository<FraudRule, UUID> {

    /**
     * Fetches all active rules for a specific tenant (VSLA group).
     * This allows different groups to have different sensitivity levels.
     */
    List<FraudRule> findByTenantIdAndIsActiveTrue(UUID tenantId);

    /**
     * Finds a rule by its specific name and tenant.
     */
    List<FraudRule> findByRuleNameAndTenantId(String ruleName, UUID tenantId);
}
