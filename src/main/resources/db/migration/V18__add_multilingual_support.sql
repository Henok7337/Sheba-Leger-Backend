-- ============================================================
-- V18__add_multilingual_support.sql
-- Enables multi-language support for SMS and USSD
-- (Renamed from duplicate V10 to unique V18; all operations are idempotent)
-- ============================================================

-- 1. Update SMS Templates to support multiple languages
ALTER TABLE sms_templates
    ADD COLUMN IF NOT EXISTS language VARCHAR(20) DEFAULT 'ENGLISH';

-- Remove the old unique constraint on template_name (safe if already gone)
ALTER TABLE sms_templates
    DROP CONSTRAINT IF EXISTS sms_templates_template_name_key;

-- Add new unique constraint for the same template type in different languages (idempotent)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'uk_template_type_language'
    ) THEN
        ALTER TABLE sms_templates ADD CONSTRAINT uk_template_type_language UNIQUE (type, language);
    END IF;
END $$;

-- 2. Convert USSD Menu Display Text to JSONB for dynamic translations
-- Only rename display_text if it still exists (not yet renamed)
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'ussd_menus' AND column_name = 'display_text'
    ) THEN
        ALTER TABLE ussd_menus RENAME COLUMN display_text TO display_translations_old;
    END IF;
END $$;

-- Add display_translations column if not already present
ALTER TABLE ussd_menus
    ADD COLUMN IF NOT EXISTS display_translations JSONB;

-- Migrate existing English data into the new JSONB format (only where not yet migrated)
UPDATE ussd_menus
    SET display_translations = jsonb_build_object('ENGLISH', display_translations_old)
    WHERE display_translations_old IS NOT NULL
      AND display_translations IS NULL;

-- Drop the old column if it still exists
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'ussd_menus' AND column_name = 'display_translations_old'
    ) THEN
        ALTER TABLE ussd_menus DROP COLUMN display_translations_old;
    END IF;
END $$;

-- 3. Comments
COMMENT ON COLUMN sms_templates.language IS 'The target language for this specific template version';
COMMENT ON COLUMN ussd_menus.display_translations IS 'JSON map of languages to text: {"ENGLISH": "Balance", "AMHARIC": "ሂሳብ"}';
