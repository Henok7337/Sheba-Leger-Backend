-- V12__normalize_locations_data.sql
-- No-op migration.
-- Legacy `locations` rows are now tolerated safely in application code via
-- a resilient status converter and default tenant assignment on insert.
SELECT 1;

