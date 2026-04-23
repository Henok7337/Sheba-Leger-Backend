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

CREATE INDEX IF NOT EXISTS idx_sms_send_records_actor_id     ON sms_send_records(actor_id);
CREATE INDEX IF NOT EXISTS idx_sms_send_records_template_id  ON sms_send_records(template_id);
CREATE INDEX IF NOT EXISTS idx_sms_send_records_started_at   ON sms_send_records(started_at DESC);

