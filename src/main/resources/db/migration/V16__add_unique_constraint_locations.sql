-- V16__add_unique_constraint_locations.sql
-- Add unique constraint to prevent duplicate locations for the same tenant+region+subcity+woreda+kebele

CREATE UNIQUE INDEX IF NOT EXISTS uq_locations_tenant_region_subcity_woreda_kebele
    ON locations(tenant_id, region, COALESCE(subcity, ''), COALESCE(woreda, ''), COALESCE(kebele, ''));
