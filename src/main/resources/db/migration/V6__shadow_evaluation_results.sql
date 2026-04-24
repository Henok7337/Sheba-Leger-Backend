-- ============================================================
-- V6__shadow_evaluation_results.sql
-- Shadow Evaluation Results table for A/B testing analytics
-- ============================================================

-- ── Shadow Evaluation Results ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS shadow_evaluation_results (
    id                      UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    transaction_id          UUID         NOT NULL REFERENCES transactions(id) ON DELETE CASCADE,
    member_id               UUID         REFERENCES members(id) ON DELETE SET NULL,
    group_id                UUID         REFERENCES vsla_groups(id) ON DELETE SET NULL,
    model_version           VARCHAR(100),
    risk_score              DOUBLE PRECISION,
    would_alert             BOOLEAN,
    severity                VARCHAR(20) CHECK (severity IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    alert_type              VARCHAR(40) CHECK (alert_type IN ('VELOCITY_VIOLATION','ROUND_NUMBER_ANOMALY','UNUSUAL_WITHDRAWAL','DUPLICATE_TRANSACTION','ACCOUNT_TAKEOVER_RISK','INSIDER_FRAUD','AI_MODEL_DETECTION')),
    evaluation_details      JSONB,
    processing_time_ms      BIGINT,
    evaluated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    is_experimental         BOOLEAN      NOT NULL DEFAULT false
);

-- ── Indexes for performance ──────────────────────────────────────────────
CREATE INDEX IF NOT EXISTS idx_shadow_eval_transaction_id ON shadow_evaluation_results(transaction_id);
CREATE INDEX IF NOT EXISTS idx_shadow_eval_member_id ON shadow_evaluation_results(member_id);
CREATE INDEX IF NOT EXISTS idx_shadow_eval_group_id ON shadow_evaluation_results(group_id);
CREATE INDEX IF NOT EXISTS idx_shadow_eval_model_version ON shadow_evaluation_results(model_version);
CREATE INDEX IF NOT EXISTS idx_shadow_eval_evaluated_at ON shadow_evaluation_results(evaluated_at);
CREATE INDEX IF NOT EXISTS idx_shadow_eval_would_alert ON shadow_evaluation_results(would_alert);
CREATE INDEX IF NOT EXISTS idx_shadow_eval_experimental ON shadow_evaluation_results(is_experimental);

-- ── Comments ────────────────────────────────────────────────────────────
COMMENT ON TABLE shadow_evaluation_results IS 'Stores results from shadow mode fraud evaluations for A/B testing and model performance analytics';
COMMENT ON COLUMN shadow_evaluation_results.model_version IS 'Identifier for the model or filter version used in evaluation';
COMMENT ON COLUMN shadow_evaluation_results.risk_score IS 'Calculated risk score from 0.0 to 1.0';
COMMENT ON COLUMN shadow_evaluation_results.would_alert IS 'Whether this evaluation would have triggered an alert';
COMMENT ON COLUMN shadow_evaluation_results.evaluation_details IS 'Detailed evaluation results and metadata as JSON';
COMMENT ON COLUMN shadow_evaluation_results.processing_time_ms IS 'Time taken to perform the evaluation in milliseconds';
COMMENT ON COLUMN shadow_evaluation_results.is_experimental IS 'Whether this was an experimental evaluation vs production';