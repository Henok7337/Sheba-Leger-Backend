-- Flyway Migration Script: V11__create_translation_messages_table.sql
-- Description: Creates the dynamic language translation catalog table with unique composite constraints.

CREATE TABLE translation_messages (
    id BIGSERIAL PRIMARY KEY,
    message_key VARCHAR(255) NOT NULL,
    locale VARCHAR(10) NOT NULL,
    translated_value TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Index for speedy runtime localization lookups across standard requests
CREATE UNIQUE INDEX idx_translation_key_locale_active 
ON translation_messages(message_key, locale) 
WHERE is_active = TRUE;

-- Trigger/Function execution mapping to handle automated updated_at row changes natively in PostgreSQL
CREATE OR REPLACE FUNCTION update_translation_messages_timestamp()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_update_translation_messages_timestamp
BEFORE UPDATE ON translation_messages
FOR EACH ROW
EXECUTION PROCEDURE update_translation_messages_timestamp();
