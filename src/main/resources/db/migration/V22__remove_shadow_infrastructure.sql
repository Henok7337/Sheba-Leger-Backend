-- Migration Version: V22__remove_shadow_infrastructure.sql
-- Description: Removes the shadow mode A/B testing infrastructure that is no longer used.
-- Safe to run multiple times — uses IF EXISTS guards.

DROP TABLE IF EXISTS shadow_evaluation_results;

ALTER TABLE fraud_alerts DROP COLUMN IF EXISTS is_shadow_mode;
