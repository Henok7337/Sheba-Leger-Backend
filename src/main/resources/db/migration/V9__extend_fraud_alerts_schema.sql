-- ============================================================
-- V9__extend_fraud_alerts_schema.sql
-- Align fraud_alerts table with current FraudAlert entity
-- ============================================================

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS rule_id UUID;

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS risk_score DOUBLE PRECISION;

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS justification TEXT;

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS evidence_data JSONB;

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS confirmed_fraud BOOLEAN;

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS feedback_provided_by VARCHAR(255);

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS feedback_provided_at TIMESTAMPTZ;

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS feedback_note VARCHAR(1000);

ALTER TABLE fraud_alerts
    ADD COLUMN IF NOT EXISTS is_shadow_mode BOOLEAN NOT NULL DEFAULT FALSE;

CREATE INDEX IF NOT EXISTS idx_fraud_alerts_rule_id ON fraud_alerts(rule_id);
CREATE INDEX IF NOT EXISTS idx_fraud_alerts_confirmed_fraud ON fraud_alerts(confirmed_fraud);
CREATE INDEX IF NOT EXISTS idx_fraud_alerts_shadow_mode ON fraud_alerts(is_shadow_mode);
