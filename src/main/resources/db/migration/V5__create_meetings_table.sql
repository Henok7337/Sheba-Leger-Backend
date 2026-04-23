-- V5__create_meetings_table.sql
-- Creates the meetings table and adds scheduled_at column

CREATE TABLE IF NOT EXISTS meetings (
    id                   UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    group_id             UUID          NOT NULL REFERENCES vsla_groups(id),
    confirmation_message VARCHAR(1000) NOT NULL,
    started_by           VARCHAR(100)  NOT NULL,
    status               VARCHAR(20)   NOT NULL DEFAULT 'OPEN'
                                     CHECK (status IN ('OPEN','CLOSED','CANCELLED')),
    started_at           TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    scheduled_at         TIMESTAMPTZ,
    closed_at            TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_meetings_group_id ON meetings(group_id);
CREATE INDEX IF NOT EXISTS idx_meetings_status   ON meetings(status);
CREATE INDEX IF NOT EXISTS idx_meetings_scheduled_at ON meetings(scheduled_at);
