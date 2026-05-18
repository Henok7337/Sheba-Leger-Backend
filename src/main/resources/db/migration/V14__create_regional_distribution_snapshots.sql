-- V14__create_regional_distribution_snapshots.sql
-- Persist regional VSLA aggregates so reports can read precomputed totals.

CREATE TABLE IF NOT EXISTS regional_distribution_snapshots (
    region VARCHAR(100) PRIMARY KEY,
    group_count BIGINT NOT NULL DEFAULT 0,
    total_capital DECIMAL(19, 4) NOT NULL DEFAULT 0,
    total_capital_percentage DECIMAL(7, 2) NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);