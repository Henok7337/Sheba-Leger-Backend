-- Migration Version: V15__seed_default_fraud_rules.sql
-- Description: Seeds baseline default fraud rules to eliminate empty array evaluations on fresh setups.

-- Create a standardized default global system tenant UUID for master rule fallback structures
-- (Replace '00000000-0000-0000-0000-000000000000' with your actual root system tenant ID if applicable)

INSERT INTO fraud_rules (id, tenant_id, rule_type, threshold_value, risk_level, is_active, description, created_at, updated_at)
VALUES 
    -- 1. Velocity Checking Rule
    ('a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d', '00000000-0000-0000-0000-000000000000', 'VELOCITY', 10.0, 'HIGH', true, 'Flags accounts executing anomalous frequencies of transaction additions within a short window prior to device sync.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- 2. Benford's Law Financial Distortion Rule
    ('b2c3d4e5-f6a7-8b9c-0d1e-2f3a4b5c6d7e', '00000000-0000-0000-0000-000000000000', 'BENFORD', 0.35, 'CRITICAL', true, 'Detects deviations from Benford’s Law logarithmic distribution indicating manual ledger tampering and synthetic balance adjustments.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- 3. Behavioral Off-Hours Entry Rule
    ('c3d4e5f6-a7b8-9c0d-1e2f-3a4b5c6d7e8f', '00000000-0000-0000-0000-000000000000', 'BEHAVIORAL', 0.0, 'MEDIUM', true, 'Identifies out-of-schedule administrative entries pushed during anomalous midnight windows pointing to uncollateralized internal modifications.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- 4. Overriding & Contribution Tampering Rule
    ('d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f9a', '00000000-0000-0000-0000-000000000000', 'COLLUSION', 5.0, 'CRITICAL', true, 'Flags instances where a Secretary or internal Group Leader modifies meeting contributions retroactively post-sync.', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
