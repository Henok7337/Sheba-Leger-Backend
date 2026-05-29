-- Issue 10: ensure members.consistency_score always has a value so the
-- loan processing null-safe fallback always has a real default to fall back on.
ALTER TABLE members
    ALTER COLUMN consistency_score SET DEFAULT 50;

UPDATE members SET consistency_score = 50 WHERE consistency_score IS NULL;
