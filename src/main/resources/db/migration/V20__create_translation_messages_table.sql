-- ============================================================
-- V20__create_translation_messages_table.sql
-- Creates the dynamic language translation catalog table
-- (Renamed from duplicate V11 to unique V20; all operations are idempotent)
-- ============================================================

CREATE TABLE IF NOT EXISTS translation_messages (
    id BIGSERIAL PRIMARY KEY,
    message_key VARCHAR(255) NOT NULL,
    locale VARCHAR(10) NOT NULL,
    translated_value TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for speedy runtime localization lookups (idempotent)
CREATE UNIQUE INDEX IF NOT EXISTS idx_translation_key_locale_active
ON translation_messages(message_key, locale)
WHERE is_active = TRUE;

-- Function and trigger for automated updated_at row changes
CREATE OR REPLACE FUNCTION update_translation_messages_timestamp()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Create trigger only if it does not already exist
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_trigger
        WHERE tgname = 'trg_update_translation_messages_timestamp'
    ) THEN
        CREATE TRIGGER trg_update_translation_messages_timestamp
        BEFORE UPDATE ON translation_messages
        FOR EACH ROW
        EXECUTE FUNCTION update_translation_messages_timestamp();
    END IF;
END $$;
