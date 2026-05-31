ALTER TABLE loans ADD COLUMN IF NOT EXISTS meeting_id UUID REFERENCES meetings(id);
CREATE INDEX IF NOT EXISTS idx_loans_meeting_id ON loans(meeting_id);