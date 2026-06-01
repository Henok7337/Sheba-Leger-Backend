-- V23__repair_fraud_rules_schema.sql
-- Ensures fraud_rules table has columns matching the FraudRule entity,
-- correcting any schema drift from the previous V15 seed migration that
-- used wrong column names (rule_type instead of rule_name/category).

-- Create the table if it was never created by V15
CREATE TABLE IF NOT EXISTS fraud_rules (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id        UUID          NOT NULL,
    rule_name        VARCHAR(100)  NOT NULL DEFAULT 'unknown',
    category         VARCHAR(50)   NOT NULL DEFAULT 'BEHAVIORAL',
    description      TEXT,
    threshold_value  NUMERIC(19,2) NOT NULL DEFAULT 0,
    risk_level       VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    logic_parameters JSONB,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    version          BIGINT        NOT NULL DEFAULT 0
);

-- Add columns that may be missing if the old V15 (with rule_type) ran first
ALTER TABLE fraud_rules ADD COLUMN IF NOT EXISTS rule_name        VARCHAR(100) NOT NULL DEFAULT 'unknown';
ALTER TABLE fraud_rules ADD COLUMN IF NOT EXISTS category         VARCHAR(50)  NOT NULL DEFAULT 'BEHAVIORAL';
ALTER TABLE fraud_rules ADD COLUMN IF NOT EXISTS logic_parameters JSONB;
ALTER TABLE fraud_rules ADD COLUMN IF NOT EXISTS version          BIGINT       NOT NULL DEFAULT 0;

-- Remove any stale rows seeded with null rule_name by the old migration
DELETE FROM fraud_rules WHERE rule_name = 'unknown' AND version = 0;

CREATE INDEX IF NOT EXISTS idx_fraud_rules_tenant_id ON fraud_rules(tenant_id);
CREATE INDEX IF NOT EXISTS idx_fraud_rules_category  ON fraud_rules(category);
CREATE INDEX IF NOT EXISTS idx_fraud_rules_is_active ON fraud_rules(is_active);