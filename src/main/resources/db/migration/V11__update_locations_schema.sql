-- V11__update_locations_schema.sql
-- Add tenant_id, subcity, woreda, kebele columns to locations table
-- Remove location_name column (no longer needed)

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS tenant_id UUID NOT NULL DEFAULT gen_random_uuid();

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS subcity VARCHAR(100);

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS woreda VARCHAR(100);

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS kebele VARCHAR(100);

ALTER TABLE locations
    DROP COLUMN IF EXISTS location_name;

ALTER TABLE locations
    DROP CONSTRAINT IF EXISTS locations_location_name_key;

CREATE INDEX IF NOT EXISTS idx_locations_tenant_id ON locations(tenant_id);
CREATE INDEX IF NOT EXISTS idx_locations_tenant_region ON locations(tenant_id, region);
