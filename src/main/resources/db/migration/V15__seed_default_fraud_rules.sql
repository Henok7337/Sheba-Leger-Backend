-- Migration Version: V15__seed_default_fraud_rules.sql
-- Description: Seeds baseline default fraud rules for the global system tenant.
-- Uses ON CONFLICT DO NOTHING so re-runs are safe.

INSERT INTO fraud_rules (id, tenant_id, rule_name, category, threshold_value, risk_level, is_active, description, created_at, updated_at)
VALUES
    -- 1. Benford's Law — statistical digit-distribution analysis (run nightly in batch)
    ('b2c3d4e5-f6a7-8b9c-0d1e-2f3a4b5c6d7e',
     '00000000-0000-0000-0000-000000000000',
     'BENFORD_LAW',
     'BENFORD',
     0.35,
     'HIGH',
     true,
     'Detects deviations from Benford''s Law logarithmic distribution indicating manual ledger tampering or synthetic balance adjustments.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- 2. Behavioral anomaly — XGBoost AI model (per-transaction, advanced engine)
    ('c3d4e5f6-a7b8-9c0d-1e2f-3a4b5c6d7e8f',
     '00000000-0000-0000-0000-000000000000',
     'BEHAVIORAL_ANOMALY',
     'BEHAVIORAL',
     0.80,
     'HIGH',
     true,
     'XGBoost model detects transaction patterns that match known fraud profiles based on amount, timing, balance deltas, and member history.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- 3. Attendance gate — cross-references contributions against meeting attendance records
    ('d4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f9a',
     '00000000-0000-0000-0000-000000000000',
     'ATTENDANCE_GATE',
     'INTEGRITY',
     1.0,
     'CRITICAL',
     true,
     'Flags SAVING or DEPOSIT transactions submitted for a meeting the member was officially marked absent for — indicates attendance spoofing.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),

    -- 4. Collusion / device sharing — multiple members syncing from the same device
    ('e5f6a7b8-c9d0-1e2f-3a4b-5c6d7e8f9a0b',
     '00000000-0000-0000-0000-000000000000',
     'COLLUSION_DEVICE',
     'COLLUSION',
     2.0,
     'HIGH',
     true,
     'Detects when more than the allowed number of distinct members have synced from the same device fingerprint within 30 days — indicates account-sharing or coordinated fraud.',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)

ON CONFLICT (id) DO NOTHING;
