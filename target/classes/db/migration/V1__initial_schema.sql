-- ============================================================
-- V1__initial_schema.sql
-- Sheba Ledger Core Server — full initial schema
-- Compatible with PostgreSQL 15 – 18
-- ============================================================

-- ── Extensions (requires superuser OR pre-installed in template1) ─────────
-- Run these manually as postgres superuser if the extensions are not
-- already present in your DB: CREATE EXTENSION IF NOT EXISTS "pgcrypto";
DO $$ BEGIN
    CREATE EXTENSION IF NOT EXISTS "pgcrypto";
EXCEPTION WHEN OTHERS THEN
    RAISE NOTICE 'pgcrypto extension could not be created: %. Skipping.', SQLERRM;
END $$;

DO $$ BEGIN
    CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
EXCEPTION WHEN OTHERS THEN
    RAISE NOTICE 'uuid-ossp extension could not be created: %. Skipping.', SQLERRM;
END $$;

-- ── Sequences ────────────────────────────────────────────────────────────
CREATE SEQUENCE IF NOT EXISTS audit_log_seq START 1 INCREMENT 1;

-- ── Locations ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS locations (
    id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    location_name   VARCHAR(150) NOT NULL UNIQUE,
    region          VARCHAR(100) NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
                      CHECK (status IN ('ACTIVE','INACTIVE')),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ── VSLA Groups ──────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS vsla_groups (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    group_name      VARCHAR(120)  NOT NULL UNIQUE,
    share_value     NUMERIC(19,4) NOT NULL CHECK (share_value >= 10),
    interest_rate   NUMERIC(19,4) NOT NULL CHECK (interest_rate >= 0 AND interest_rate <= 0.50),
    total_capital   NUMERIC(19,4) NOT NULL DEFAULT 0 CHECK (total_capital >= 0),
    status          VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE'
                      CHECK (status IN ('ACTIVE','INACTIVE','ARCHIVED')),
    location_id     UUID          REFERENCES locations(id) ON DELETE SET NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── Members ──────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS members (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    identity_user_id    VARCHAR(200)  NOT NULL UNIQUE,
    full_name           VARCHAR(150)  NOT NULL,
    phone_number        VARCHAR(20)   NOT NULL UNIQUE,
    consistency_score   INTEGER       NOT NULL DEFAULT 50
                          CHECK (consistency_score >= 0 AND consistency_score <= 100),
    total_savings       NUMERIC(19,4) NOT NULL DEFAULT 0,
    total_shares        NUMERIC(19,4) NOT NULL DEFAULT 0,
    status              VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE'
                          CHECK (status IN ('ACTIVE','SUSPENDED','EXITED')),
    preferred_language  VARCHAR(20)   NOT NULL DEFAULT 'AMHARIC'
                          CHECK (preferred_language IN ('AMHARIC','OROMO','TIGRINYA','ENGLISH')),
    group_id            UUID          NOT NULL REFERENCES vsla_groups(id),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── Loans ────────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS loans (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id           UUID          NOT NULL REFERENCES members(id),
    principal           NUMERIC(19,4) NOT NULL CHECK (principal > 0),
    interest_accrued    NUMERIC(19,4) NOT NULL DEFAULT 0,
    amount_repaid       NUMERIC(19,4) NOT NULL DEFAULT 0,
    due_date            TIMESTAMPTZ,
    status              VARCHAR(20)   NOT NULL DEFAULT 'PENDING'
                          CHECK (status IN ('PENDING','ACTIVE','PAID','OVERDUE','DEFAULTED','REJECTED')),
    risk_score          INTEGER       CHECK (risk_score >= 0 AND risk_score <= 100),
    risk_justification  VARCHAR(500),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── Transactions ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS transactions (
    id                       UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id                UUID          REFERENCES members(id),
    group_id                 UUID          NOT NULL REFERENCES vsla_groups(id),
    amount                   NUMERIC(19,4) NOT NULL,
    type                     VARCHAR(20)   NOT NULL
                               CHECK (type IN ('SAVING','REPAYMENT','WITHDRAWAL',
                                               'FINE','SHARE_OUT','DEPOSIT')),
    sync_status              VARCHAR(20)   NOT NULL DEFAULT 'PENDING'
                               CHECK (sync_status IN ('PENDING','SYNCED','FAILED','CONFLICT')),
    checksum                 VARCHAR(64),
    transaction_timestamp    TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    origin_device            VARCHAR(100),
    created_at               TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── Sync Records ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS sync_records (
    sync_id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    trigger_type         VARCHAR(40)  NOT NULL,
    started_at           TIMESTAMPTZ  NOT NULL,
    completed_at         TIMESTAMPTZ,
    duration_ms          BIGINT,
    status               VARCHAR(20)  NOT NULL DEFAULT 'IN_PROGRESS'
                           CHECK (status IN ('IN_PROGRESS','COMPLETED','FAILED','PARTIAL')),
    records_sent         INTEGER,
    records_received     INTEGER,
    conflicts_detected   INTEGER,
    errors_encountered   INTEGER,
    group_id             UUID         REFERENCES vsla_groups(id),
    error_detail         VARCHAR(2000),
    initiator_device     VARCHAR(100),
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ── Backup Records ───────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS backup_records (
    backup_id        UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    type             VARCHAR(20)  NOT NULL CHECK (type IN ('MANUAL','AUTOMATIC')),
    started_at       TIMESTAMPTZ  NOT NULL,
    completed_at     TIMESTAMPTZ,
    duration_ms      BIGINT,
    status           VARCHAR(20)  NOT NULL DEFAULT 'IN_PROGRESS'
                       CHECK (status IN ('IN_PROGRESS','COMPLETED','FAILED',
                                         'RESTORING','RESTORED')),
    size_bytes       BIGINT,
    storage_location VARCHAR(500),
    label            VARCHAR(200),
    error_detail     VARCHAR(2000),
    checksum         VARCHAR(64),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ── SMS Send Records ──────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS sms_send_records (
    id                       UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_id                 VARCHAR(200)  NOT NULL,
    template_id              UUID,
    template_name            VARCHAR(100),
    template_type            VARCHAR(40),
    status                   VARCHAR(20)   NOT NULL DEFAULT 'IN_PROGRESS'
                                         CHECK (status IN ('IN_PROGRESS','SENT','FAILED')),
    recipient_count          INTEGER       NOT NULL,
    recipient_numbers_json   TEXT,
    template_variables_json  TEXT,
    request_snapshot_json    TEXT,
    rendered_message         TEXT,
    provider_response        TEXT,
    error_detail             VARCHAR(2000),
    provider                 VARCHAR(40)   NOT NULL DEFAULT 'AFRICAS_TALKING',
    started_at               TIMESTAMPTZ   NOT NULL,
    completed_at             TIMESTAMPTZ,
    created_at               TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── SMS Templates ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS sms_templates (
    id             UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    template_name  VARCHAR(100)  NOT NULL UNIQUE,
    type           VARCHAR(40)   NOT NULL,
    body           VARCHAR(1000) NOT NULL,
    description    VARCHAR(200),
    active         BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── USSD Menus ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS ussd_menus (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    menu_key         VARCHAR(100) NOT NULL,
    menu_code        VARCHAR(40)  NOT NULL,
    display_text     VARCHAR(300) NOT NULL,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    sort_order       INTEGER      NOT NULL DEFAULT 0,
    parent_menu_key  VARCHAR(100),
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ── Fraud Alerts ──────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS fraud_alerts (
    alert_id         UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    member_id        UUID          REFERENCES members(id),
    group_id         UUID          REFERENCES vsla_groups(id),
    transaction_id   UUID          REFERENCES transactions(id),
    severity         VARCHAR(20)   NOT NULL CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    alert_type       VARCHAR(40)   NOT NULL,
    description      VARCHAR(1000) NOT NULL,
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    resolved_by      VARCHAR(200),
    resolved_at      TIMESTAMPTZ,
    resolution_note  VARCHAR(500),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── Audit Logs ────────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS audit_logs (
    log_id           BIGINT        PRIMARY KEY DEFAULT nextval('audit_log_seq'),
    actor_id         VARCHAR(200)  NOT NULL,
    actor_name       VARCHAR(200),
    action           VARCHAR(100)  NOT NULL,
    entity_type      VARCHAR(100)  NOT NULL,
    entity_id        UUID,
    pre_value        JSONB,
    post_value       JSONB,
    checksum         VARCHAR(64),
    ip_address       VARCHAR(50),
    device_id        VARCHAR(100),
    event_timestamp  TIMESTAMPTZ   NOT NULL,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

-- ── Indexes ───────────────────────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_members_group_id        ON members(group_id);
CREATE INDEX IF NOT EXISTS idx_members_phone            ON members(phone_number);
CREATE INDEX IF NOT EXISTS idx_loans_member_id          ON loans(member_id);
CREATE INDEX IF NOT EXISTS idx_loans_status             ON loans(status);
CREATE INDEX IF NOT EXISTS idx_transactions_group_id    ON transactions(group_id);
CREATE INDEX IF NOT EXISTS idx_transactions_member_id   ON transactions(member_id);
CREATE INDEX IF NOT EXISTS idx_transactions_sync_status ON transactions(sync_status);
CREATE INDEX IF NOT EXISTS idx_sync_records_group_id    ON sync_records(group_id);
CREATE INDEX IF NOT EXISTS idx_fraud_alerts_member_id   ON fraud_alerts(member_id);
CREATE INDEX IF NOT EXISTS idx_fraud_alerts_active      ON fraud_alerts(is_active);
CREATE INDEX IF NOT EXISTS idx_audit_logs_actor_id      ON audit_logs(actor_id);
CREATE INDEX IF NOT EXISTS idx_audit_logs_entity_type   ON audit_logs(entity_type);
CREATE INDEX IF NOT EXISTS idx_audit_logs_event_ts      ON audit_logs(event_timestamp);

-- ── Seed: Default USSD menus ───────────────────────────────────────────────
INSERT INTO ussd_menus (menu_key, menu_code, display_text, sort_order, parent_menu_key)
VALUES
  ('MAIN_BALANCE',   '1', 'Check Balance',         1, NULL),
  ('MAIN_LOAN',      '2', 'Loan Status',            2, NULL),
  ('MAIN_REMINDER',  '3', 'Meeting Reminder',       3, NULL),
  ('MAIN_EXIT',      '0', 'Exit',                   0, NULL),
  ('BAL_SHARES',     '1', 'Share Balance',          1, 'MAIN_BALANCE'),
  ('BAL_LOAN',       '2', 'Loan Balance',           2, 'MAIN_BALANCE'),
  ('BAL_TOTAL',      '3', 'Total Savings',          3, 'MAIN_BALANCE'),
  ('LOAN_CURRENT',   '1', 'Current Loan Details',   1, 'MAIN_LOAN'),
  ('LOAN_SCHEDULE',  '2', 'Repayment Schedule',     2, 'MAIN_LOAN')
ON CONFLICT DO NOTHING;

-- ── Seed: Default SMS templates ────────────────────────────────────────────
INSERT INTO sms_templates (template_name, type, body, description)
VALUES
  ('meeting_reminder',
   'MEETING_REMINDER',
   'Dear {{memberName}}, your VSLA group meeting is scheduled. Please bring your contribution of {{amount}} ETB. — Sheba Ledger',
   'Sent 24 hours before a scheduled meeting'),
  ('contribution_confirmed',
   'CONTRIBUTION_CONFIRM',
   'Hi {{memberName}}, your savings contribution of {{amount}} ETB has been recorded. New balance: {{balance}} ETB. — Sheba Ledger',
   'Sent after a saving is recorded'),
  ('loan_approved',
   'LOAN_APPROVED',
   'Congratulations {{memberName}}! Your loan of {{amount}} ETB has been approved. Repayment due: {{dueDate}}. — Sheba Ledger',
   'Sent when a loan is approved'),
  ('loan_rejected',
   'LOAN_REJECTED',
   'Dear {{memberName}}, your loan application has not been approved at this time. Please speak to your group secretary. — Sheba Ledger',
   'Sent when a loan is rejected'),
  ('repayment_reminder',
   'REPAYMENT_REMINDER',
   'Dear {{memberName}}, your loan repayment of {{amount}} ETB is due on {{dueDate}}. Please ensure timely payment. — Sheba Ledger',
   'Sent 3 days before repayment due date'),
  ('fraud_alert',
   'FRAUD_ALERT',
   'SECURITY ALERT: Unusual activity detected on account {{memberName}}. If this was not you, contact your NGO admin immediately. — Sheba Ledger',
   'Sent on high-severity fraud detection')
ON CONFLICT DO NOTHING;
