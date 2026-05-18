-- ============================================================
-- V10__add_multilingual_support.sql
-- Enables multi-language support for SMS and USSD
-- ============================================================

-- 1. Update SMS Templates to support multiple languages
ALTER TABLE sms_templates 
    ADD COLUMN IF NOT EXISTS language VARCHAR(20) DEFAULT 'ENGLISH';

-- Remove the old unique constraint on template_name
ALTER TABLE sms_templates 
    DROP CONSTRAINT IF EXISTS sms_templates_template_name_key;

-- Add new unique constraint for the same template type in different languages
ALTER TABLE sms_templates 
    ADD CONSTRAINT uk_template_type_language UNIQUE (type, language);

-- 2. Convert USSD Menu Display Text to JSONB for dynamic translations
-- We rename the column to display_translations to match the new Map structure in Java
ALTER TABLE ussd_menus 
    RENAME COLUMN display_text TO display_translations_old;

ALTER TABLE ussd_menus 
    ADD COLUMN display_translations JSONB;

-- Migrate existing English data into the new JSONB format
UPDATE ussd_menus 
    SET display_translations = jsonb_build_object('ENGLISH', display_translations_old)
    WHERE display_translations_old IS NOT NULL;

ALTER TABLE ussd_menus 
    DROP COLUMN display_translations_old;

-- 3. Update Audit Logs to track language-related changes
COMMENT ON COLUMN sms_templates.language IS 'The target language for this specific template version';
COMMENT ON COLUMN ussd_menus.display_translations IS 'JSON map of languages to text: {"ENGLISH": "Balance", "AMHARIC": "ሂሳብ"}';
