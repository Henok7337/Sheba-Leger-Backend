package com.shebaledger.core.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Seeds the four default fraud detection rules on first startup when the
 * fraud_rules table is empty. This runs in every environment because Flyway
 * is disabled in the local profile, so V15__seed_default_fraud_rules.sql
 * never executes automatically during development.
 *
 * Safe to run repeatedly — uses ON CONFLICT DO NOTHING.
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class FraudRulesInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        try {
            Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM fraud_rules", Integer.class);
            if (count != null && count > 0) {
                log.debug("FraudRulesInitializer — {} rule(s) already present, skipping seed.", count);
                return;
            }
        } catch (Exception e) {
            log.warn("FraudRulesInitializer — could not query fraud_rules (table may not exist yet): {}", e.getMessage());
            return;
        }

        log.info("FraudRulesInitializer — fraud_rules table is empty, seeding default rules.");

        String sql = """
                INSERT INTO fraud_rules
                    (id, tenant_id, rule_name, category, threshold_value, risk_level, is_active, description, created_at, updated_at)
                VALUES
                    ('b2c3d4e5-f6a7-8b9c-0d1e-2f3a4b5c6d7e',
                     '00000000-0000-0000-0000-000000000000',
                     'BENFORD_LAW', 'BENFORD', 0.35, 'HIGH', true,
                     'Detects deviations from Benford''s Law logarithmic distribution indicating manual ledger tampering or synthetic balance adjustments.',
                     NOW(), NOW()),
                    ('c3d4e5f6-a7b8-9c0d-1e2f-3a4b5c6d7e8f',
                     '00000000-0000-0000-0000-000000000000',
                     'BEHAVIORAL_ANOMALY', 'BEHAVIORAL', 0.80, 'HIGH', true,
                     'XGBoost model detects transaction patterns that match known fraud profiles based on amount, timing, balance deltas, and member history.',
                     NOW(), NOW()),
                    ('d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f9a',
                     '00000000-0000-0000-0000-000000000000',
                     'ATTENDANCE_GATE', 'INTEGRITY', 1.0, 'CRITICAL', true,
                     'Flags SAVING or DEPOSIT transactions submitted for a meeting the member was officially marked absent for — indicates attendance spoofing.',
                     NOW(), NOW()),
                    ('e5f6a7b8-c9d0-1e2f-3a4b-5c6d7e8f9a0b',
                     '00000000-0000-0000-0000-000000000000',
                     'COLLUSION_DEVICE', 'COLLUSION', 2.0, 'HIGH', true,
                     'Detects when more than the allowed number of distinct members have synced from the same device fingerprint within 30 days.',
                     NOW(), NOW())
                ON CONFLICT (id) DO NOTHING
                """;

        try {
            int inserted = jdbcTemplate.update(sql);
            log.info("FraudRulesInitializer — seeded {} default fraud rule(s).", inserted);
        } catch (Exception e) {
            log.error("FraudRulesInitializer — failed to seed fraud rules: {}", e.getMessage());
        }
    }
}
