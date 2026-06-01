-- V15__seed_default_fraud_rules.sql
-- Creates the fraud_rules table with the schema matching the FraudRule entity.
-- No seed data is injected. Rules are managed via the /v1/fraud/rules API.

CREATE TABLE IF NOT EXISTS fraud_rules (
    id               UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id        UUID          NOT NULL,
    rule_name        VARCHAR(100)  NOT NULL,
    category         VARCHAR(50)   NOT NULL,
    description      TEXT,
    threshold_value  NUMERIC(19,2) NOT NULL,
    risk_level       VARCHAR(20)   NOT NULL,
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    logic_parameters JSONB,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    version          BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_fraud_rules_tenant_id  ON fraud_rules(tenant_id);
CREATE INDEX IF NOT EXISTS idx_fraud_rules_category   ON fraud_rules(category);
CREATE INDEX IF NOT EXISTS idx_fraud_rules_is_active  ON fraud_rules(is_active);