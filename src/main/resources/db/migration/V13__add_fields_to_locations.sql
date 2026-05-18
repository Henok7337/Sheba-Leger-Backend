-- V13__add_fields_to_locations.sql
-- Add maximum_members, interest_rate, and share_value columns to locations table

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS maximum_members INT;

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS interest_rate DECIMAL(5, 2);

ALTER TABLE locations
    ADD COLUMN IF NOT EXISTS share_value DECIMAL(19, 4);
